package com.deeksha.failureanalyzer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** A cluster of failures that share the same signature (gateway + error code + method + normalized message). */
@Entity
@Table(name = "failure_group")
@Getter
@Setter
@NoArgsConstructor
public class FailureGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String signature;

    @Column(nullable = false, length = 64)
    private String gateway;

    @Column(nullable = false, length = 64)
    private String errorCode;

    @Column(length = 32)
    private String paymentMethod;

    @Column(nullable = false)
    private long occurrenceCount;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private Instant firstSeenAt;

    @Column(nullable = false)
    private Instant lastSeenAt;
}
