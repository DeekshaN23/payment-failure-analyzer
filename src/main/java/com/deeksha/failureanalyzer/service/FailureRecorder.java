package com.deeksha.failureanalyzer.service;

import com.deeksha.failureanalyzer.domain.FailedTransaction;
import com.deeksha.failureanalyzer.domain.FailureGroup;
import com.deeksha.failureanalyzer.repository.FailedTransactionRepository;
import com.deeksha.failureanalyzer.repository.FailureGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Short database transactions only. The slow LLM call happens outside of them, so no connection is held open
 * while waiting on the network.
 */
@Service
@RequiredArgsConstructor
public class FailureRecorder {

    private final FailureGroupRepository groups;
    private final FailedTransactionRepository transactions;

    /**
     * Runs in its own transaction: if two requests race to create the same group, the loser's unique-key violation
     * rolls back only this small transaction and the caller can simply re-read the winner's row.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public FailureGroup createGroup(String signature, FailedTransaction tx) {
        FailureGroup group = new FailureGroup();
        group.setSignature(signature);
        group.setGateway(tx.getGateway());
        group.setErrorCode(tx.getErrorCode());
        group.setPaymentMethod(tx.getPaymentMethod());
        group.setOccurrenceCount(0);
        group.setTotalAmount(BigDecimal.ZERO);
        group.setFirstSeenAt(tx.getFailedAt());
        group.setLastSeenAt(tx.getFailedAt());
        return groups.saveAndFlush(group);
    }

    @Transactional
    public FailedTransaction saveAndCount(FailedTransaction tx, Long groupId) {
        tx.setGroup(groups.getReferenceById(groupId));
        FailedTransaction saved = transactions.save(tx);
        groups.recordOccurrence(groupId, tx.getAmount());
        groups.bumpLastSeen(groupId, tx.getFailedAt());
        groups.lowerFirstSeen(groupId, tx.getFailedAt());
        return saved;
    }
}
