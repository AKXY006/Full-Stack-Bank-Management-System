package com.bank.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bank.entity.BankTransaction;
import com.bank.entity.TransactionStatus;
import com.bank.entity.TransactionType;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {

    Optional<BankTransaction> findByReference(String reference);

    Optional<BankTransaction> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"entries", "entries.account"})
    @Query("select t from BankTransaction t where t.reference = :reference")
    Optional<BankTransaction> findWithEntriesByReference(@Param("reference") String reference);

    long countByCreatedAtGreaterThanEqual(Instant since);

    @Query("""
            select coalesce(sum(t.amount), 0)
            from BankTransaction t
            where t.type = :type and t.status = :status and t.createdAt >= :since
            """)
    BigDecimal sumAmountSince(
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status,
            @Param("since") Instant since
    );
}
