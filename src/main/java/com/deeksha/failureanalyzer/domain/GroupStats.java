package com.deeksha.failureanalyzer.domain;

import java.math.BigDecimal;
import java.time.Instant;

/** Context pulled from MySQL and given to the model alongside the representative failure. */
public record GroupStats(
        long occurrenceCount,
        long distinctMerchants,
        double averageRetryCount,
        BigDecimal totalAmount,
        Instant firstSeenAt,
        Instant lastSeenAt) {
}
