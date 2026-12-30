package com.bank.service;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.dto.BankDtos;
import com.bank.dto.PageResponse;
import com.bank.entity.Address;
import com.bank.entity.Bank;
import com.bank.exception.BusinessRuleException;
import com.bank.exception.ConflictException;
import com.bank.exception.NotFoundException;
import com.bank.mapper.BankMapper;
import com.bank.repository.AccountRepository;
import com.bank.repository.BankRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BankService {

    private final BankRepository bankRepository;
    private final AccountRepository accountRepository;

    @Transactional(readOnly = true)
    public List<BankDtos.BankResponse> listActiveBanks() {
        return bankRepository.findByActiveTrueOrderByBankNameAsc().stream()
                .map(BankMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<BankDtos.BankResponse> listActiveBanks(Pageable pageable) {
        Page<Bank> page = bankRepository.findByActiveTrue(pageable);
        return PageResponse.from(page, BankMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public BankDtos.BankResponse getBank(Integer bankId) {
        return BankMapper.toResponse(requireBank(bankId));
    }

    @Transactional(readOnly = true)
    public BankDtos.BankResponse getBankByIfsc(String ifscCode) {
        Bank bank = bankRepository.findByIfscCodeIgnoreCase(ifscCode.trim())
                .orElseThrow(() -> new NotFoundException("Bank not found for IFSC " + ifscCode));
        return BankMapper.toResponse(bank);
    }

    @Transactional(readOnly = true)
    public BankDtos.BankResponse getBankByContactNumber(String contactNumber) {
        Bank bank = bankRepository.findByContactNumber(contactNumber.trim())
                .orElseThrow(() -> new NotFoundException("Bank not found for contact number " + contactNumber));
        return BankMapper.toResponse(bank);
    }

    @Transactional(readOnly = true)
    public List<BankDtos.BankResponse> getBanksByCity(String city) {
        List<Bank> banks = bankRepository.findByAddressCityIgnoreCase(city.trim());
        if (banks.isEmpty()) {
            throw new NotFoundException("No bank branches found in " + city);
        }
        return banks.stream().map(BankMapper::toResponse).toList();
    }

    @Transactional
    public BankDtos.BankResponse createBank(BankDtos.CreateBankRequest request) {
        String ifsc = request.ifscCode().trim().toUpperCase(Locale.ROOT);
        String contactNumber = request.contactNumber().trim();

        if (bankRepository.existsByIfscCodeIgnoreCase(ifsc)) {
            throw new ConflictException("A bank branch with this IFSC code already exists");
        }
        if (bankRepository.existsByContactNumber(contactNumber)) {
            throw new ConflictException("A bank branch with this contact number already exists");
        }

        Bank bank = new Bank();
        bank.setBankName(request.bankName().trim());
        bank.setIfscCode(ifsc);
        bank.setBranchName(request.branchName().trim());
        bank.setContactNumber(contactNumber);
        bank.setEmail(trimToNull(request.email()));
        bank.setActive(true);
        bank.setAddress(toAddress(request.address()));

        return BankMapper.toResponse(bankRepository.save(bank));
    }

    @Transactional
    public BankDtos.BankResponse updateBank(Integer bankId, BankDtos.UpdateBankRequest request) {
        Bank bank = requireBank(bankId);

        if (request.contactNumber() != null) {
            String contactNumber = request.contactNumber().trim();
            bankRepository.findByContactNumber(contactNumber)
                    .filter(existing -> !existing.getBankId().equals(bankId))
                    .ifPresent(existing -> {
                        throw new ConflictException("A bank branch with this contact number already exists");
                    });
            bank.setContactNumber(contactNumber);
        }
        if (request.bankName() != null) {
            bank.setBankName(request.bankName().trim());
        }
        if (request.branchName() != null) {
            bank.setBranchName(request.branchName().trim());
        }
        if (request.email() != null) {
            bank.setEmail(trimToNull(request.email()));
        }
        if (request.active() != null) {
            bank.setActive(request.active());
        }
        if (request.address() != null) {
            applyAddress(bank.getAddress(), request.address());
        }

        return BankMapper.toResponse(bankRepository.save(bank));
    }

    @Transactional
    public void deleteBank(Integer bankId) {
        Bank bank = requireBank(bankId);
        if (accountRepository.existsByBankBankId(bankId)) {
            throw new BusinessRuleException(
                    "BANK_HAS_ACCOUNTS",
                    "Bank cannot be deleted while it has linked accounts"
            );
        }
        bankRepository.delete(bank);
    }

    @Transactional(readOnly = true)
    public Bank requireBank(Integer bankId) {
        return bankRepository.findById(bankId)
                .orElseThrow(() -> new NotFoundException("Bank", bankId));
    }

    private Address toAddress(BankDtos.AddressRequest request) {
        Address address = new Address();
        applyAddress(address, request);
        return address;
    }

    private void applyAddress(Address address, BankDtos.AddressRequest request) {
        address.setStreet(request.street().trim());
        address.setCity(request.city().trim());
        address.setState(request.state().trim());
        address.setPincode(request.pincode().trim());
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
