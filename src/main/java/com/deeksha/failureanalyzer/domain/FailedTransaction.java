package com.deeksha.failureanalyzer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "failed_transaction")
@Getter
@Setter
@NoArgsConstructor
public class FailedTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Optional link to the id of the row in the Payment Analytics Gateway's transactions table. */
    private Long transactionId;

    @Column(nullable = false, length = 64)
    private String transactionRef;

    @Column(length = 64)
    private String merchantId;

    @Column(length = 64)
    private String userId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(length = 32)
    private String paymentMethod;

    @Column(nullable = false, length = 64)
    private String gateway;

    @Column(nullable = false, length = 64)
    private String errorCode;

    @Column(length = 1000)
    private String errorMessage;

    @Column(columnDefinition = "TEXT")
    private String gatewayResponse;

    @Column(nullable = false)
    private int retryCount;

    @Column(nullable = false)
    private Instant failedAt;

    @Column(nullable = false)
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private FailureGroup group;

    /** Read-only mirror of the FK, so the group id can be read without touching the lazy association. */
    @Column(name = "group_id", insertable = false, updatable = false)
    private Long groupId;
}
