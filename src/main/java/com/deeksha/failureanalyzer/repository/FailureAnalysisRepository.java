package com.deeksha.failureanalyzer.repository;

import com.deeksha.failureanalyzer.domain.FailureAnalysis;
import com.deeksha.failureanalyzer.dto.RootCauseSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FailureAnalysisRepository extends JpaRepository<FailureAnalysis, Long> {

    Optional<FailureAnalysis> findByGroupId(Long groupId);

    List<FailureAnalysis> findByGroupIdIn(Collection<Long> groupIds);

    @Query("""
            select new com.deeksha.failureanalyzer.dto.RootCauseSummary(
                a.rootCauseKey, a.category, count(g), sum(g.occurrenceCount), sum(g.totalAmount))
            from FailureAnalysis a join a.group g
            group by a.rootCauseKey, a.category
            order by sum(g.occurrenceCount) desc
            """)
    List<RootCauseSummary> summarizeRootCauses();
}
