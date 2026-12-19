package com.deeksha.failureanalyzer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record FailureRequest(
        Long transactionId,
        @NotBlank @Size(max = 64) String transactionRef,
        @Size(max = 64) String merchantId,
        @Size(max = 64) String userId,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @Size(min = 3, max = 3) String currency,
        @Size(max = 32) String paymentMethod,
        @NotBlank @Size(max = 64) String gateway,
        @NotBlank @Size(max = 64) String errorCode,
        @Size(max = 1000) String errorMessage,
        @Size(max = 20000) String gatewayResponse,
        @PositiveOrZero Integer retryCount,
        Instant failedAt) {
}
