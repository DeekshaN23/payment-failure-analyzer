package com.deeksha.failureanalyzer.repository;

import com.deeksha.failureanalyzer.domain.FailureGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface FailureGroupRepository extends JpaRepository<FailureGroup, Long> {

    Optional<FailureGroup> findBySignature(String signature);

    // Counters are updated in SQL (not read-modify-write) so concurrent ingestion cannot lose updates.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update FailureGroup g set g.occurrenceCount = g.occurrenceCount + 1, "
            + "g.totalAmount = g.totalAmount + :amount where g.id = :id")
    int recordOccurrence(@Param("id") Long id, @Param("amount") BigDecimal amount);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update FailureGroup g set g.lastSeenAt = :ts where g.id = :id and g.lastSeenAt < :ts")
    int bumpLastSeen(@Param("id") Long id, @Param("ts") Instant ts);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update FailureGroup g set g.firstSeenAt = :ts where g.id = :id and g.firstSeenAt > :ts")
    int lowerFirstSeen(@Param("id") Long id, @Param("ts") Instant ts);
}
