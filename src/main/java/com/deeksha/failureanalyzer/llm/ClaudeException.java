package com.deeksha.failureanalyzer.llm;

/** Raised when the Claude API cannot produce a usable analysis. */
public class ClaudeException extends RuntimeException {

    private final boolean retryable;

    public ClaudeException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public ClaudeException(String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
