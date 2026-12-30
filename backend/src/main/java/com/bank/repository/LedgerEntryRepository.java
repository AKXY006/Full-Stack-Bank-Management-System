package com.bank.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bank.entity.EntryDirection;
import com.bank.entity.LedgerEntry;
import com.bank.entity.TransactionStatus;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    @EntityGraph(attributePaths = "transaction")
    Page<LedgerEntry> findByAccountAccountId(Integer accountId, Pageable pageable);

    @EntityGraph(attributePaths = "transaction")
    Page<LedgerEntry> findByAccountAccountIdAndCreatedAtBetween(
            Integer accountId,
            Instant from,
            Instant to,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "transaction")
    Page<LedgerEntry> findByAccountOwnerId(Long ownerId, Pageable pageable);

    @EntityGraph(attributePaths = "transaction")
    List<LedgerEntry> findTop10ByAccountAccountIdOrderByCreatedAtDesc(Integer accountId);

    @EntityGraph(attributePaths = "transaction")
    List<LedgerEntry> findTop10ByAccountOwnerIdOrderByCreatedAtDesc(Long ownerId);

    @EntityGraph(attributePaths = "transaction")
    Optional<LedgerEntry> findFirstByTransactionReferenceAndAccountAccountId(
            String reference,
            Integer accountId
    );

    @Query("""
            select coalesce(sum(e.amount), 0)
            from LedgerEntry e
            where e.account.accountId = :accountId
              and e.direction = :direction
              and e.transaction.status = :status
              and e.createdAt >= :since
            """)
    BigDecimal sumAmountSince(
            @Param("accountId") Integer accountId,
            @Param("direction") EntryDirection direction,
            @Param("status") TransactionStatus status,
            @Param("since") Instant since
    );

    @Query("""
            select coalesce(sum(e.amount), 0)
            from LedgerEntry e
            where e.account.owner.id = :ownerId
              and e.direction = :direction
              and e.transaction.status = :status
              and e.createdAt >= :since
            """)
    BigDecimal sumOwnerAmountSince(
            @Param("ownerId") Long ownerId,
            @Param("direction") EntryDirection direction,
            @Param("status") TransactionStatus status,
            @Param("since") Instant since
    );
}
