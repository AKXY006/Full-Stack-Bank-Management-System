package com.bank.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.dto.BeneficiaryDtos;
import com.bank.entity.Account;
import com.bank.entity.AccountStatus;
import com.bank.entity.AppUser;
import com.bank.entity.Beneficiary;
import com.bank.exception.BusinessRuleException;
import com.bank.exception.ConflictException;
import com.bank.exception.NotFoundException;
import com.bank.mapper.BeneficiaryMapper;
import com.bank.repository.AccountRepository;
import com.bank.repository.AppUserRepository;
import com.bank.repository.BeneficiaryRepository;
import com.bank.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final AccountRepository accountRepository;
    private final AppUserRepository userRepository;

    @Transactional(readOnly = true)
    public List<BeneficiaryDtos.BeneficiaryResponse> list(UserPrincipal principal) {
        return beneficiaryRepository.findByOwnerIdOrderByNameAsc(principal.id()).stream()
                .map(BeneficiaryMapper::toResponse)
                .toList();
    }

    @Transactional
    public BeneficiaryDtos.BeneficiaryResponse create(
            UserPrincipal principal,
            BeneficiaryDtos.CreateBeneficiaryRequest request
    ) {
        Account recipientAccount = accountRepository.findByAccountNumber(request.accountNumber())
                .orElseThrow(() -> new NotFoundException(
                        "No Bankly account exists with number " + request.accountNumber()
                ));
        if (recipientAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "ACCOUNT_NOT_ACTIVE",
                    "Account number " + request.accountNumber() + " is "
                            + recipientAccount.getStatus().name().toLowerCase() + " and cannot be saved as a beneficiary"
            );
        }
        if (beneficiaryRepository.existsByOwnerIdAndAccountNumber(principal.id(), request.accountNumber())) {
            throw new ConflictException("This account is already saved as a beneficiary");
        }

        AppUser owner = userRepository.findById(principal.id())
                .orElseThrow(() -> new NotFoundException("User", principal.id()));

        String bankName = trimToNull(request.bankName());
        if (bankName == null && recipientAccount.getBank() != null) {
            bankName = recipientAccount.getBank().getBankName();
        }

        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setOwner(owner);
        beneficiary.setName(request.name().trim());
        beneficiary.setAccountNumber(request.accountNumber());
        beneficiary.setBankName(bankName);
        beneficiary.setNickname(trimToNull(request.nickname()));
        return BeneficiaryMapper.toResponse(beneficiaryRepository.save(beneficiary));
    }

    @Transactional
    public BeneficiaryDtos.BeneficiaryResponse update(
            UserPrincipal principal,
            Long beneficiaryId,
            BeneficiaryDtos.UpdateBeneficiaryRequest request
    ) {
        Beneficiary beneficiary = requireBeneficiary(principal.id(), beneficiaryId);
        beneficiary.setName(request.name().trim());
        beneficiary.setBankName(trimToNull(request.bankName()));
        beneficiary.setNickname(trimToNull(request.nickname()));
        return BeneficiaryMapper.toResponse(beneficiaryRepository.save(beneficiary));
    }

    @Transactional
    public void delete(UserPrincipal principal, Long beneficiaryId) {
        Beneficiary beneficiary = requireBeneficiary(principal.id(), beneficiaryId);
        beneficiaryRepository.delete(beneficiary);
    }

    private Beneficiary requireBeneficiary(Long ownerId, Long beneficiaryId) {
        return beneficiaryRepository.findByIdAndOwnerId(beneficiaryId, ownerId)
                .orElseThrow(() -> new NotFoundException("Beneficiary", beneficiaryId));
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
