package com.deeksha.failureanalyzer.service;

import com.deeksha.failureanalyzer.domain.FailureGroup;
import com.deeksha.failureanalyzer.domain.GroupStats;
import com.deeksha.failureanalyzer.repository.FailedTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Pulls group-level context from MySQL so the model sees scale and spread, not just one error string. */
@Service
@RequiredArgsConstructor
public class ContextEnricher {

    private final FailedTransactionRepository transactions;

    public GroupStats statsFor(FailureGroup group) {
        Double averageRetries = transactions.averageRetryCount(group.getId());
        return new GroupStats(
                group.getOccurrenceCount(),
                transactions.countDistinctMerchants(group.getId()),
                averageRetries == null ? 0.0 : averageRetries,
                group.getTotalAmount(),
                group.getFirstSeenAt(),
                group.getLastSeenAt());
    }
}
