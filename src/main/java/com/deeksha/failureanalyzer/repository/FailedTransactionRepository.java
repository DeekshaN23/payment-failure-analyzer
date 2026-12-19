package com.deeksha.failureanalyzer.repository;

import com.deeksha.failureanalyzer.domain.FailedTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {

    List<FailedTransaction> findTop20ByGroupIdOrderByFailedAtDesc(Long groupId);

    Optional<FailedTransaction> findFirstByGroupIdOrderByFailedAtDesc(Long groupId);

    @Query("select count(distinct t.merchantId) from FailedTransaction t where t.groupId = :groupId")
    long countDistinctMerchants(@Param("groupId") Long groupId);

    @Query("select avg(t.retryCount) from FailedTransaction t where t.groupId = :groupId")
    Double averageRetryCount(@Param("groupId") Long groupId);
}
