package com.deeksha.failureanalyzer.service;

import com.deeksha.failureanalyzer.domain.FailedTransaction;
import com.deeksha.failureanalyzer.domain.FailureAnalysis;
import com.deeksha.failureanalyzer.domain.FailureGroup;
import com.deeksha.failureanalyzer.dto.Mappers;
import com.deeksha.failureanalyzer.dto.Responses.FailureResponse;
import com.deeksha.failureanalyzer.dto.Responses.GroupDetailResponse;
import com.deeksha.failureanalyzer.dto.Responses.GroupResponse;
import com.deeksha.failureanalyzer.dto.RootCauseSummary;
import com.deeksha.failureanalyzer.repository.FailedTransactionRepository;
import com.deeksha.failureanalyzer.repository.FailureAnalysisRepository;
import com.deeksha.failureanalyzer.repository.FailureGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QueryService {

    private final FailedTransactionRepository transactions;
    private final FailureGroupRepository groups;
    private final FailureAnalysisRepository analyses;

    public FailureResponse getFailure(Long id) {
        FailedTransaction t = transactions.findById(id)
                .orElseThrow(() -> new NotFoundException("Failure " + id + " not found"));
        FailureGroup group = groups.findById(t.getGroupId())
                .orElseThrow(() -> new NotFoundException("Group " + t.getGroupId() + " not found"));
        FailureAnalysis analysis = analyses.findByGroupId(group.getId()).orElse(null);
        return Mappers.toFailureResponse(t.getId(), t.getTransactionRef(), group, analysis);
    }

    public List<GroupResponse> listGroups(int page, int size) {
        List<FailureGroup> pageContent = groups
                .findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurrenceCount")))
                .getContent();
        List<Long> ids = pageContent.stream().map(FailureGroup::getId).toList();
        Map<Long, FailureAnalysis> byGroup = analyses.findByGroupIdIn(ids).stream()
                .collect(Collectors.toMap(a -> a.getGroup().getId(), Function.identity()));
        return pageContent.stream()
                .map(g -> Mappers.toGroupResponse(g, byGroup.get(g.getId())))
                .toList();
    }

    public GroupDetailResponse getGroup(Long id) {
        FailureGroup group = groups.findById(id)
                .orElseThrow(() -> new NotFoundException("Group " + id + " not found"));
        FailureAnalysis analysis = analyses.findByGroupId(id).orElse(null);
        return new GroupDetailResponse(
                Mappers.toGroupResponse(group, analysis),
                transactions.findTop20ByGroupIdOrderByFailedAtDesc(id).stream().map(Mappers::toItem).toList());
    }

    public List<RootCauseSummary> rootCauseSummary() {
        return analyses.summarizeRootCauses();
    }
}
