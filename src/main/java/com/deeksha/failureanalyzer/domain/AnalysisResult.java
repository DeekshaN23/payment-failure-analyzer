package com.deeksha.failureanalyzer.domain;

/** Validated output of an analysis, whether it came from Claude or from the rule-based fallback. */
public record AnalysisResult(
        FailureCategory category,
        String rootCauseKey,
        String rootCause,
        double confidence,
        String suggestedFix,
        boolean retryable) {
}
