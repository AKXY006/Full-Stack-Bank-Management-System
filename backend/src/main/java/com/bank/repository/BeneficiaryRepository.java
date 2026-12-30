package com.bank.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bank.entity.Beneficiary;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {

    List<Beneficiary> findByOwnerIdOrderByNameAsc(Long ownerId);

    Optional<Beneficiary> findByIdAndOwnerId(Long id, Long ownerId);

    boolean existsByOwnerIdAndAccountNumber(Long ownerId, Long accountNumber);
}
