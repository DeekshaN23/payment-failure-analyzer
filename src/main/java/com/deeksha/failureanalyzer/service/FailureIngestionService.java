package com.deeksha.failureanalyzer.service;

import com.deeksha.failureanalyzer.domain.FailedTransaction;
import com.deeksha.failureanalyzer.domain.FailureAnalysis;
import com.deeksha.failureanalyzer.domain.FailureGroup;
import com.deeksha.failureanalyzer.dto.FailureRequest;
import com.deeksha.failureanalyzer.dto.Mappers;
import com.deeksha.failureanalyzer.dto.Responses.FailureResponse;
import com.deeksha.failureanalyzer.repository.FailureGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Entry point of the pipeline: store the failure, attach it to a group by signature, and make sure the group has
 * an analysis (one Claude call per new signature, cached afterwards).
 */
@Service
@RequiredArgsConstructor
public class FailureIngestionService {

    private final SignatureService signatures;
    private final FailureGroupRepository groups;
    private final FailureRecorder recorder;
    private final FailureAnalysisService analysisService;

    public FailureResponse ingest(FailureRequest request) {
        FailedTransaction draft = toEntity(request);
        String signature = signatures.compute(draft);

        Long groupId = groups.findBySignature(signature)
                .map(FailureGroup::getId)
                .orElseGet(() -> createGroupSafely(signature, draft).getId());

        FailedTransaction saved = recorder.saveAndCount(draft, groupId);
        FailureAnalysis analysis = analysisService.ensureForGroup(groupId, saved);
        FailureGroup group = groups.findById(groupId).orElseThrow();
        return Mappers.toFailureResponse(saved.getId(), saved.getTransactionRef(), group, analysis);
    }

    public List<FailureResponse> ingestBatch(List<FailureRequest> requests) {
        return requests.stream().map(this::ingest).toList();
    }

    private FailureGroup createGroupSafely(String signature, FailedTransaction draft) {
        try {
            return recorder.createGroup(signature, draft);
        } catch (DataIntegrityViolationException e) {
            return groups.findBySignature(signature).orElseThrow(() -> e);
        }
    }

    private FailedTransaction toEntity(FailureRequest r) {
        Instant now = Instant.now();
        FailedTransaction t = new FailedTransaction();
        t.setTransactionId(r.transactionId());
        t.setTransactionRef(r.transactionRef().trim());
        t.setMerchantId(r.merchantId());
        t.setUserId(r.userId());
        t.setAmount(r.amount());
        t.setCurrency(r.currency() == null ? "INR" : r.currency().toUpperCase());
        t.setPaymentMethod(r.paymentMethod());
        t.setGateway(r.gateway().trim());
        t.setErrorCode(r.errorCode().trim());
        t.setErrorMessage(r.errorMessage());
        t.setGatewayResponse(r.gatewayResponse());
        t.setRetryCount(r.retryCount() == null ? 0 : r.retryCount());
        t.setFailedAt(r.failedAt() == null ? now : r.failedAt());
        t.setCreatedAt(now);
        return t;
    }
}
