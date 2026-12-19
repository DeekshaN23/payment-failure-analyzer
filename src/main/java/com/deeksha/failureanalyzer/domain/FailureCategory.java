package com.deeksha.failureanalyzer.domain;

public enum FailureCategory {
    INSUFFICIENT_FUNDS,
    CARD_DECLINED,
    AUTHENTICATION_FAILED,
    FRAUD_SUSPECTED,
    NETWORK_TIMEOUT,
    GATEWAY_ERROR,
    INVALID_REQUEST,
    CONFIGURATION_ERROR,
    UNKNOWN;

    /** Lenient parse: anything the model returns that is not a known category becomes UNKNOWN. */
    public static FailureCategory fromString(String raw) {
        if (raw == null) {
            return UNKNOWN;
        }
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return UNKNOWN;
        }
    }
}
