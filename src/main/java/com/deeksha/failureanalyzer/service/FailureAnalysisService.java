package com.deeksha.failureanalyzer.service;

import com.deeksha.failureanalyzer.config.AnthropicProperties;
import com.deeksha.failureanalyzer.domain.AnalysisResult;
import com.deeksha.failureanalyzer.domain.FailedTransaction;
import com.deeksha.failureanalyzer.domain.FailureAnalysis;
import com.deeksha.failureanalyzer.domain.FailureGroup;
import com.deeksha.failureanalyzer.domain.GroupStats;
import com.deeksha.failureanalyzer.llm.ClaudeClient;
import com.deeksha.failureanalyzer.llm.ClaudeException;
import com.deeksha.failureanalyzer.llm.RuleBasedAnalyzer;
import com.deeksha.failureanalyzer.repository.FailedTransactionRepository;
import com.deeksha.failureanalyzer.repository.FailureAnalysisRepository;
import com.deeksha.failureanalyzer.repository.FailureGroupRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Read-through cache around the LLM: one analysis per failure group. Deliberately not @Transactional, so the
 * Claude call never holds a database connection.
 */
@Service
@RequiredArgsConstructor
public class FailureAnalysisService {

    public static final String SOURCE_CLAUDE = "CLAUDE";
    public static final String SOURCE_FALLBACK = "FALLBACK";
    private static final String FALLBACK_MODEL = "rules-v1";

    private static final Logger log = LoggerFactory.getLogger(FailureAnalysisService.class);

    private final FailureAnalysisRepository analyses;
    private final FailureGroupRepository groups;
    private final FailedTransactionRepository transactions;
    private final ContextEnricher enricher;
    private final ClaudeClient claude;
    private final RuleBasedAnalyzer fallback;
    private final AnthropicProperties props;

    /** Returns the cached analysis for the group, creating it (one Claude call) if this is a new signature. */
    public FailureAnalysis ensureForGroup(Long groupId, FailedTransaction sample) {
        Optional<FailureAnalysis> existing = analyses.findByGroupId(groupId);
        if (existing.isPresent() && !isRetryDue(existing.get())) {
            return existing.get();
        }
        return runAnalysis(groupId, sample, existing.orElse(null), false);
    }

    /** Forces a fresh Claude analysis for a group, for example after the prompt or model changed. */
    public FailureAnalysis reanalyze(Long groupId) {
        FailedTransaction sample = transactions.findFirstByGroupIdOrderByFailedAtDesc(groupId)
                .orElseThrow(() -> new NotFoundException("No failures recorded for group " + groupId));
        FailureAnalysis existing = analyses.findByGroupId(groupId).orElse(null);
        return runAnalysis(groupId, sample, existing, true);
    }

    private boolean isRetryDue(FailureAnalysis analysis) {
        return SOURCE_FALLBACK.equals(analysis.getSource())
                && claude.isConfigured()
                && analysis.getUpdatedAt().isBefore(Instant.now().minus(Duration.ofMinutes(props.fallbackRetryMinutes())));
    }

    private FailureAnalysis runAnalysis(Long groupId, FailedTransaction sample, FailureAnalysis existing, boolean force) {
        FailureGroup group = groups.findById(groupId)
                .orElseThrow(() -> new NotFoundException("Group " + groupId + " not found"));
        GroupStats stats = enricher.statsFor(group);

        AnalysisResult result;
        String source;
        String model;
        try {
            result = claude.analyze(sample, stats);
            source = SOURCE_CLAUDE;
            model = props.model();
        } catch (ClaudeException e) {
            if (force) {
                throw e;
            }
            log.warn("Claude unavailable for group {}, using rule-based fallback: {}", groupId, e.getMessage());
            if (existing != null) {
                // A fallback result is already stored: just restart its cooldown instead of rewriting it.
                existing.setUpdatedAt(Instant.now());
                return analyses.save(existing);
            }
            result = fallback.analyze(sample);
            source = SOURCE_FALLBACK;
            model = FALLBACK_MODEL;
        }
        return save(group, existing, result, source, model);
    }

    private FailureAnalysis save(FailureGroup group, FailureAnalysis existing, AnalysisResult result,
                                 String source, String model) {
        Instant now = Instant.now();
        FailureAnalysis analysis = existing != null ? existing : new FailureAnalysis();
        if (existing == null) {
            analysis.setGroup(group);
            analysis.setCreatedAt(now);
        }
        analysis.setCategory(result.category());
        analysis.setRootCauseKey(result.rootCauseKey());
        analysis.setRootCause(result.rootCause());
        analysis.setConfidence(result.confidence());
        analysis.setSuggestedFix(result.suggestedFix());
        analysis.setRetryable(result.retryable());
        analysis.setSource(source);
        analysis.setModel(model);
        analysis.setUpdatedAt(now);
        try {
            return analyses.save(analysis);
        } catch (DataIntegrityViolationException e) {
            // Another request analyzed the same new group first (unique key on group_id): use its result.
            return analyses.findByGroupId(group.getId()).orElseThrow(() -> e);
        }
    }
}
