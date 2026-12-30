package com.bank.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bank.entity.Account;
import com.bank.entity.AccountStatus;
import com.bank.entity.AccountType;

import jakarta.persistence.LockModeType;

public interface AccountRepository extends JpaRepository<Account, Integer> {

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    List<Account> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    Page<Account> findByOwnerId(Long ownerId, Pageable pageable);

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    Optional<Account> findByAccountIdAndOwnerId(Integer accountId, Long ownerId);

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    Optional<Account> findByAccountNumberAndOwnerId(Long accountNumber, Long ownerId);

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    Optional<Account> findByAccountNumber(Long accountNumber);

    boolean existsByAccountNumber(Long accountNumber);

    boolean existsByBankBankId(Integer bankId);

    long countByOwnerId(Long ownerId);

    long countByStatus(AccountStatus status);

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    Page<Account> findByStatus(AccountStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    Page<Account> findByAccountType(AccountType accountType, Pageable pageable);

    @EntityGraph(attributePaths = {"bank", "bank.address"})
    Page<Account> findByStatusAndAccountType(AccountStatus status, AccountType accountType, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.accountNumber = :accountNumber")
    Optional<Account> findByAccountNumberForUpdate(@Param("accountNumber") Long accountNumber);

    @Query("""
            select coalesce(sum(a.balance), 0)
            from Account a
            where a.owner.id = :ownerId and a.status <> :closedStatus
            """)
    BigDecimal totalBalanceByOwnerId(
            @Param("ownerId") Long ownerId,
            @Param("closedStatus") AccountStatus closedStatus
    );

    @Query("""
            select coalesce(sum(a.balance), 0)
            from Account a
            where a.status <> :closedStatus
            """)
    BigDecimal totalBalance(@Param("closedStatus") AccountStatus closedStatus);
}
