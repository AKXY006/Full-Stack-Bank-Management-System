package com.bank.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.config.BankingProperties;
import com.bank.dto.AccountDtos;
import com.bank.dto.AdminDtos;
import com.bank.dto.PageResponse;
import com.bank.dto.TransactionDtos;
import com.bank.entity.AccountStatus;
import com.bank.entity.AccountType;
import com.bank.entity.AppUser;
import com.bank.entity.BankTransaction;
import com.bank.entity.Role;
import com.bank.entity.TransactionStatus;
import com.bank.entity.TransactionType;
import com.bank.entity.UserStatus;
import com.bank.exception.ForbiddenException;
import com.bank.exception.NotFoundException;
import com.bank.mapper.TransactionMapper;
import com.bank.mapper.UserMapper;
import com.bank.repository.AccountRepository;
import com.bank.repository.AppUserRepository;
import com.bank.repository.BankTransactionRepository;
import com.bank.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AppUserRepository userRepository;
    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final AccountService accountService;
    private final BankingProperties bankingProperties;

    @Transactional(readOnly = true)
    public PageResponse<AdminDtos.CustomerResponse> listCustomers(String query, Pageable pageable) {
        String normalizedQuery = trimToNull(query);
        Page<AppUser> page = userRepository.search(normalizedQuery, pageable);
        return PageResponse.from(page, user ->
                UserMapper.toCustomer(user, accountRepository.countByOwnerId(user.getId())));
    }

    @Transactional(readOnly = true)
    public AdminDtos.CustomerResponse getCustomer(Long userId) {
        AppUser user = requireUser(userId);
        return UserMapper.toCustomer(user, accountRepository.countByOwnerId(user.getId()));
    }

    @Transactional
    public AdminDtos.CustomerResponse updateCustomerStatus(
            UserPrincipal admin,
            Long userId,
            UserStatus status
    ) {
        AppUser user = requireUser(userId);
        if (user.getId().equals(admin.id()) && status != UserStatus.ACTIVE) {
            throw new ForbiddenException("You cannot suspend or close your own account");
        }
        user.setStatus(status);
        if (status != UserStatus.ACTIVE) {
            user.setTokenVersion(user.getTokenVersion() + 1);
        }
        return UserMapper.toCustomer(userRepository.save(user), accountRepository.countByOwnerId(userId));
    }

    @Transactional
    public AdminDtos.CustomerResponse updateCustomerRole(
            UserPrincipal admin,
            Long userId,
            Role role
    ) {
        AppUser user = requireUser(userId);
        if (user.getId().equals(admin.id()) && role != Role.ADMIN) {
            throw new ForbiddenException("You cannot remove your own administrator role");
        }
        if (user.getRole() == Role.ADMIN && role != Role.ADMIN && userRepository.countByRole(Role.ADMIN) <= 1) {
            throw new ForbiddenException("At least one administrator account must remain");
        }
        user.setRole(role);
        user.setTokenVersion(user.getTokenVersion() + 1);
        return UserMapper.toCustomer(userRepository.save(user), accountRepository.countByOwnerId(userId));
    }

    @Transactional(readOnly = true)
    public PageResponse<AccountDtos.AccountResponse> listAccounts(
            AccountStatus status,
            AccountType accountType,
            Pageable pageable
    ) {
        return accountService.adminListAccounts(status, accountType, pageable);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionDtos.TransactionDetailResponse> listTransactions(Pageable pageable) {
        Page<BankTransaction> page = bankTransactionRepository.findAll(pageable);
        return PageResponse.from(page, TransactionMapper::toDetailResponse);
    }

    @Transactional(readOnly = true)
    public AdminDtos.AdminDashboardResponse dashboard() {
        Instant startOfDay = LocalDate.now(ZoneId.of(bankingProperties.zoneId()))
                .atStartOfDay(ZoneId.of(bankingProperties.zoneId()))
                .toInstant();
        return new AdminDtos.AdminDashboardResponse(
                userRepository.countByRole(Role.CUSTOMER),
                userRepository.countByStatus(UserStatus.ACTIVE),
                accountRepository.count(),
                accountRepository.totalBalance(AccountStatus.CLOSED),
                bankTransactionRepository.countByCreatedAtGreaterThanEqual(startOfDay),
                bankTransactionRepository.sumAmountSince(
                        TransactionType.TRANSFER, TransactionStatus.SUCCESS, startOfDay)
        );
    }

    private AppUser requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User", userId));
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
