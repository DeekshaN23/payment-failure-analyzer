package com.deeksha.failureanalyzer.dto;

import com.deeksha.failureanalyzer.domain.FailureCategory;

import java.math.BigDecimal;

/** "47 failures, 3 root causes": one row per root cause across all groups. */
public record RootCauseSummary(
        String rootCauseKey,
        FailureCategory category,
        Long groupCount,
        Long failureCount,
        BigDecimal totalAmount) {
}
