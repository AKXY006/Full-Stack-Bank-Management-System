package com.bank.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bank.entity.Bank;

public interface BankRepository extends JpaRepository<Bank, Integer> {

    Optional<Bank> findByIfscCodeIgnoreCase(String ifscCode);

    Optional<Bank> findByContactNumber(String contactNumber);

    boolean existsByIfscCodeIgnoreCase(String ifscCode);

    boolean existsByContactNumber(String contactNumber);

    @EntityGraph(attributePaths = "address")
    List<Bank> findByActiveTrueOrderByBankNameAsc();

    @EntityGraph(attributePaths = "address")
    Page<Bank> findByActiveTrue(Pageable pageable);

    @EntityGraph(attributePaths = "address")
    List<Bank> findByAddressCityIgnoreCase(String city);

    @EntityGraph(attributePaths = "address")
    List<Bank> findAll();
}
