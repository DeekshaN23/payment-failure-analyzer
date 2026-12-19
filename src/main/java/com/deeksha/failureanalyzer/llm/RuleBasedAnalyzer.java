package com.deeksha.failureanalyzer.llm;

import com.deeksha.failureanalyzer.domain.AnalysisResult;
import com.deeksha.failureanalyzer.domain.FailedTransaction;
import com.deeksha.failureanalyzer.domain.FailureCategory;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Deterministic fallback used when Claude is unavailable, so ingestion never fails because of the LLM. */
@Component
public class RuleBasedAnalyzer {

    private static final double FALLBACK_CONFIDENCE = 0.4;

    public AnalysisResult analyze(FailedTransaction t) {
        String haystack = (nullToEmpty(t.getErrorCode()) + " " + nullToEmpty(t.getErrorMessage()))
                .toLowerCase(Locale.ROOT);

        if (containsAny(haystack, "insufficient", "low balance")) {
            return result(FailureCategory.INSUFFICIENT_FUNDS, "insufficient_funds", true,
                    "The payer's account or card did not have enough available balance.",
                    "Ask the customer to use another payment method or top up and retry.");
        }
        if (containsAny(haystack, "timeout", "timed out")) {
            return result(FailureCategory.NETWORK_TIMEOUT, "timeout", true,
                    "The gateway or issuer did not respond within the allowed time.",
                    "Retry with exponential backoff and check the gateway's status page.");
        }
        if (containsAny(haystack, "3ds", "otp", "authentication", "auth_failed")) {
            return result(FailureCategory.AUTHENTICATION_FAILED, "authentication_failed", false,
                    "The customer's authentication step (for example 3DS or OTP) did not complete.",
                    "Prompt the customer to retry authentication or use a different method.");
        }
        if (containsAny(haystack, "fraud", "risk", "blocked")) {
            return result(FailureCategory.FRAUD_SUSPECTED, "fraud_suspected", false,
                    "The payment was stopped by a fraud or risk rule.",
                    "Review the risk rule that fired before asking the customer to retry.");
        }
        if (containsAny(haystack, "declin", "do_not_honor", "expired", "cvv")) {
            return result(FailureCategory.CARD_DECLINED, "card_declined", false,
                    "The issuing bank declined the card.",
                    "Ask the customer to check the card details or contact their bank.");
        }
        if (containsAny(haystack, "invalid", "bad_request", "missing")) {
            return result(FailureCategory.INVALID_REQUEST, "invalid_request", false,
                    "The request sent to the gateway was rejected as malformed or incomplete.",
                    "Validate the request payload against the gateway's API documentation.");
        }
        if (containsAny(haystack, "5xx", "unavailable", "gateway", "internal")) {
            return result(FailureCategory.GATEWAY_ERROR, "gateway_error", true,
                    "The payment gateway reported an internal or availability error.",
                    "Retry later and check the gateway's status page.");
        }
        return result(FailureCategory.UNKNOWN, "unknown", false,
                "The error code and message did not match any known pattern.",
                "Inspect the raw gateway response and escalate if the failure rate is rising.");
    }

    private static AnalysisResult result(FailureCategory category, String key, boolean retryable,
                                         String rootCause, String fix) {
        return new AnalysisResult(category, key,
                rootCause + " (Rule-based classification; AI analysis was unavailable.)",
                FALLBACK_CONFIDENCE, fix, retryable);
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
