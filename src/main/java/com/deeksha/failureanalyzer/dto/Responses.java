package com.deeksha.failureanalyzer.dto;

import com.deeksha.failureanalyzer.domain.FailureCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class Responses {

    private Responses() {
    }

    public record AnalysisDto(
            FailureCategory category,
            String rootCauseKey,
            String rootCause,
            double confidence,
            String suggestedFix,
            boolean retryable,
            String source,
            String model) {
    }

    public record FailureResponse(
            Long failureId,
            String transactionRef,
            Long groupId,
            String signature,
            long groupOccurrences,
            AnalysisDto analysis) {
    }

    public record GroupResponse(
            Long id,
            String signature,
            String gateway,
            String errorCode,
            String paymentMethod,
            long occurrenceCount,
            BigDecimal totalAmount,
            Instant firstSeenAt,
            Instant lastSeenAt,
            AnalysisDto analysis) {
    }

    public record FailureItem(
            Long id,
            String transactionRef,
            String merchantId,
            BigDecimal amount,
            String errorMessage,
            int retryCount,
            Instant failedAt) {
    }

    public record GroupDetailResponse(GroupResponse group, List<FailureItem> recentFailures) {
    }
}
