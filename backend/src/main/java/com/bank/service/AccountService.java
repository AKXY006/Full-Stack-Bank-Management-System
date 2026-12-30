package com.bank.service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.config.BankingProperties;
import com.bank.dto.AccountDtos;
import com.bank.dto.PageResponse;
import com.bank.entity.Account;
import com.bank.entity.AccountStatus;
import com.bank.entity.AccountType;
import com.bank.entity.AppUser;
import com.bank.entity.Bank;
import com.bank.exception.BusinessRuleException;
import com.bank.exception.MinimumBalanceException;
import com.bank.exception.NotFoundException;
import com.bank.mapper.AccountMapper;
import com.bank.repository.AccountRepository;
import com.bank.repository.AppUserRepository;
import com.bank.repository.BankRepository;
import com.bank.security.UserPrincipal;
import com.bank.util.MoneyUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {

    private static final long ACCOUNT_NUMBER_OFFSET = 100_000_000_000L;
    private static final long ACCOUNT_NUMBER_RANGE = 900_000_000_000L;

    private final AccountRepository accountRepository;
    private final BankRepository bankRepository;
    private final AppUserRepository userRepository;
    private final TransactionService transactionService;
    private final BankingProperties bankingProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AccountDtos.AccountResponse openAccount(
            UserPrincipal principal,
            Integer bankId,
            AccountDtos.OpenAccountRequest request
    ) {
        Bank bank = bankRepository.findById(bankId)
                .orElseThrow(() -> new NotFoundException("Bank", bankId));
        if (!bank.isActive()) {
            throw new BusinessRuleException("BANK_INACTIVE", "This bank branch is not accepting new accounts");
        }

        AccountType accountType = parseAccountType(request.accountType());
        BigDecimal initialDeposit = MoneyUtils.normalize(request.initialDeposit());
        if (initialDeposit.compareTo(accountType.minimumBalance()) < 0) {
            throw new MinimumBalanceException(
                    "Minimum opening deposit for " + accountType.name() + " is "
                            + accountType.minimumBalance().setScale(2).toPlainString()
            );
        }

        AppUser owner = userRepository.findById(principal.id())
                .orElseThrow(() -> new NotFoundException("User", principal.id()));

        Account account = new Account();
        account.setAccountNumber(generateAccountNumber());
        account.setAccountHolderName(owner.getFullName());
        account.setAccountType(accountType);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(initialDeposit);
        account.setCurrency(bankingProperties.currency());
        account.setInterestRate(accountType.interestRate());
        account.setBank(bank);
        account.setOwner(owner);

        Account saved = accountRepository.save(account);
        transactionService.recordOpening(saved);

        log.info("Opened {} account {} for {}", accountType, saved.getAccountNumber(), owner.getEmail());
        return AccountMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AccountDtos.AccountResponse> listAccounts(UserPrincipal principal) {
        return accountRepository.findByOwnerIdOrderByCreatedAtDesc(principal.id()).stream()
                .map(AccountMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<AccountDtos.AccountResponse> listAccounts(UserPrincipal principal, Pageable pageable) {
        Page<Account> page = accountRepository.findByOwnerId(principal.id(), pageable);
        return PageResponse.from(page, AccountMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AccountDtos.AccountResponse getAccount(UserPrincipal principal, Integer accountId) {
        return AccountMapper.toResponse(requireOwnedAccount(accountId, principal.id()));
    }

    @Transactional(readOnly = true)
    public AccountDtos.AccountResponse getAccountByNumber(UserPrincipal principal, Long accountNumber) {
        Account account = accountRepository.findByAccountNumberAndOwnerId(accountNumber, principal.id())
                .orElseThrow(() -> new NotFoundException("Account number " + accountNumber + " was not found"));
        return AccountMapper.toResponse(account);
    }

    @Transactional(readOnly = true)
    public AccountDtos.RecipientLookupResponse lookupRecipient(Long accountNumber) {
        if (accountNumber == null || accountNumber <= 0) {
            throw new BusinessRuleException("INVALID_ACCOUNT_NUMBER", "Account number must be a positive number");
        }
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new NotFoundException(
                        "No Bankly account exists with number " + accountNumber
                ));
        Bank bank = account.getBank();
        return new AccountDtos.RecipientLookupResponse(
                account.getAccountNumber(),
                account.getAccountHolderName(),
                account.getAccountType(),
                account.getStatus(),
                bank == null ? null : bank.getBankName(),
                bank == null ? null : bank.getBranchName(),
                bank == null ? null : bank.getIfscCode()
        );
    }

    @Transactional(readOnly = true)
    public AccountDtos.AccountSummaryResponse summary(UserPrincipal principal) {
        List<Account> accounts = accountRepository.findByOwnerIdOrderByCreatedAtDesc(principal.id());
        Map<AccountType, Long> byType = new EnumMap<>(AccountType.class);
        for (Account account : accounts) {
            if (account.getStatus() != AccountStatus.CLOSED) {
                byType.merge(account.getAccountType(), 1L, Long::sum);
            }
        }
        long activeAccounts = accounts.stream().filter(account -> account.getStatus() == AccountStatus.ACTIVE).count();
        BigDecimal total = accountRepository.totalBalanceByOwnerId(principal.id(), AccountStatus.CLOSED);
        return new AccountDtos.AccountSummaryResponse(total, accounts.size(), activeAccounts, byType);
    }

    @Transactional
    public AccountDtos.AccountResponse closeAccount(UserPrincipal principal, Integer accountId) {
        Account account = requireOwnedAccount(accountId, principal.id());
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BusinessRuleException("ACCOUNT_ALREADY_CLOSED", "This account is already closed");
        }
        transactionService.settleAndClose(account, principal.email());
        account.setStatus(AccountStatus.CLOSED);
        account.setClosedAt(Instant.now());
        Account saved = accountRepository.save(account);
        log.info("Closed account {} for {}", account.getAccountNumber(), principal.email());
        return AccountMapper.toResponse(saved);
    }

    @Transactional
    public AccountDtos.AccountResponse updateStatus(Integer accountId, AccountStatus status) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new NotFoundException("Account", accountId));

        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BusinessRuleException("ACCOUNT_CLOSED", "A closed account cannot be updated");
        }
        if (status == AccountStatus.CLOSED && account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessRuleException(
                    "ACCOUNT_BALANCE_NOT_ZERO",
                    "The account balance must be zero before it can be closed"
            );
        }

        account.setStatus(status);
        account.setClosedAt(status == AccountStatus.CLOSED ? Instant.now() : null);
        return AccountMapper.toResponse(accountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public PageResponse<AccountDtos.AccountResponse> adminListAccounts(
            AccountStatus status,
            AccountType accountType,
            Pageable pageable
    ) {
        Page<Account> page;
        if (status != null && accountType != null) {
            page = accountRepository.findByStatusAndAccountType(status, accountType, pageable);
        } else if (status != null) {
            page = accountRepository.findByStatus(status, pageable);
        } else if (accountType != null) {
            page = accountRepository.findByAccountType(accountType, pageable);
        } else {
            page = accountRepository.findAll(pageable);
        }
        return PageResponse.from(page, AccountMapper::toResponse);
    }

    private Account requireOwnedAccount(Integer accountId, Long ownerId) {
        return accountRepository.findByAccountIdAndOwnerId(accountId, ownerId)
                .orElseThrow(() -> new NotFoundException("Account", accountId));
    }

    private AccountType parseAccountType(String value) {
        try {
            return AccountType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessRuleException(
                    "INVALID_ACCOUNT_TYPE",
                    "Account type must be SAVING, CURRENT or FIXED_DEPOSIT"
            );
        }
    }

    private Long generateAccountNumber() {
        for (int attempt = 0; attempt < 20; attempt++) {
            long accountNumber = ACCOUNT_NUMBER_OFFSET + secureRandom.nextLong(ACCOUNT_NUMBER_RANGE);
            if (!accountRepository.existsByAccountNumber(accountNumber)) {
                return accountNumber;
            }
        }
        throw new BusinessRuleException("ACCOUNT_NUMBER_GENERATION_FAILED", "Could not generate a unique account number");
    }
}
