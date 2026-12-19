package com.deeksha.failureanalyzer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One analysis per failure group. It doubles as the cache: later failures with the same signature reuse it. */
@Entity
@Table(name = "failure_analysis")
@Getter
@Setter
@NoArgsConstructor
public class FailureAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false, unique = true)
    private FailureGroup group;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private FailureCategory category;

    @Column(nullable = false, length = 80)
    private String rootCauseKey;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rootCause;

    @Column(nullable = false)
    private double confidence;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String suggestedFix;

    @Column(nullable = false)
    private boolean retryable;

    /** CLAUDE or FALLBACK (rule-based, used when the API is unavailable). */
    @Column(nullable = false, length = 16)
    private String source;

    @Column(length = 64)
    private String model;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;
}
