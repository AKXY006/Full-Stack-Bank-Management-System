package com.bank.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.config.BankingProperties;
import com.bank.dto.PageResponse;
import com.bank.dto.TransactionDtos;
import com.bank.entity.Account;
import com.bank.entity.AccountStatus;
import com.bank.entity.BankTransaction;
import com.bank.entity.EntryDirection;
import com.bank.entity.LedgerEntry;
import com.bank.entity.TransactionStatus;
import com.bank.entity.TransactionType;
import com.bank.exception.BusinessRuleException;
import com.bank.exception.IdempotencyConflictException;
import com.bank.exception.InsufficientFundsException;
import com.bank.exception.MinimumBalanceException;
import com.bank.exception.NotFoundException;
import com.bank.mapper.TransactionMapper;
import com.bank.repository.AccountRepository;
import com.bank.repository.BankTransactionRepository;
import com.bank.repository.LedgerEntryRepository;
import com.bank.security.UserPrincipal;
import com.bank.util.MoneyUtils;
import com.bank.util.ReferenceGenerator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final BankingProperties bankingProperties;

    @Transactional
    public TransactionDtos.TransactionEntryResponse recordOpening(Account account) {
        BankTransaction transaction = newTransaction(
                TransactionType.ACCOUNT_OPENING,
                account.getBalance(),
                "Account opened",
                null,
                account.getOwner().getEmail()
        );
        LedgerEntry entry = newEntry(
                account,
                EntryDirection.CREDIT,
                account.getBalance(),
                account.getBalance(),
                null
        );
        transaction.addEntry(entry);
        bankTransactionRepository.save(transaction);
        return TransactionMapper.toEntryResponse(entry);
    }

    @Transactional
    public void settleAndClose(Account account, String initiatedBy) {
        BigDecimal balance = account.getBalance();
        if (balance.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        BankTransaction transaction = newTransaction(
                TransactionType.WITHDRAWAL,
                balance,
                "Account closure payout",
                null,
                initiatedBy
        );
        LedgerEntry entry = newEntry(account, EntryDirection.DEBIT, balance, BigDecimal.ZERO, null);
        transaction.addEntry(entry);

        account.setBalance(BigDecimal.ZERO);
        accountRepository.save(account);
        bankTransactionRepository.save(transaction);

        log.info("Paid out {} on closure of account {}", balance, account.getAccountNumber());
    }

    @Transactional
    public TransactionDtos.TransactionEntryResponse deposit(UserPrincipal principal, TransactionDtos.MoneyRequest request) {
        return deposit(principal, request, true);
    }

    @Transactional
    public TransactionDtos.TransactionEntryResponse depositAsAdmin(
            UserPrincipal principal,
            TransactionDtos.MoneyRequest request
    ) {
        return deposit(principal, request, false);
    }

    @Transactional
    public TransactionDtos.TransactionEntryResponse withdraw(
            UserPrincipal principal,
            TransactionDtos.MoneyRequest request
    ) {
        return withdraw(principal, request, true);
    }

    @Transactional
    public TransactionDtos.TransactionEntryResponse withdrawAsAdmin(
            UserPrincipal principal,
            TransactionDtos.MoneyRequest request
    ) {
        return withdraw(principal, request, false);
    }

    @Transactional
    public TransactionDtos.TransactionEntryResponse transfer(
            UserPrincipal principal,
            TransactionDtos.TransferRequest request
    ) {
        return transfer(principal, request, true);
    }

    @Transactional
    public TransactionDtos.TransactionEntryResponse transferAsAdmin(
            UserPrincipal principal,
            TransactionDtos.TransferRequest request
    ) {
        return transfer(principal, request, false);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionDtos.TransactionEntryResponse> listTransactions(
            UserPrincipal principal,
            Pageable pageable
    ) {
        Page<LedgerEntry> page = ledgerEntryRepository.findByAccountOwnerId(principal.id(), pageable);
        return PageResponse.from(page, TransactionMapper::toEntryResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionDtos.TransactionEntryResponse> accountTransactions(
            UserPrincipal principal,
            Integer accountId,
            Pageable pageable
    ) {
        requireOwnedAccount(accountId, principal.id());
        Page<LedgerEntry> page = ledgerEntryRepository.findByAccountAccountId(accountId, pageable);
        return PageResponse.from(page, TransactionMapper::toEntryResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionDtos.TransactionEntryResponse> statement(
            UserPrincipal principal,
            Integer accountId,
            LocalDate from,
            LocalDate to,
            Pageable pageable
    ) {
        Account account = requireOwnedAccount(accountId, principal.id());
        ZoneId zone = ZoneId.of(bankingProperties.zoneId());
        LocalDate today = LocalDate.now(zone);
        LocalDate fromDate = from == null ? today.minusDays(30) : from;
        LocalDate toDate = to == null ? today : to;

        if (fromDate.isAfter(toDate)) {
            throw new BusinessRuleException("INVALID_DATE_RANGE", "Statement start date must be before the end date");
        }

        Instant fromInstant = fromDate.atStartOfDay(zone).toInstant();
        Instant toInstant = toDate.plusDays(1).atStartOfDay(zone).toInstant();

        Page<LedgerEntry> page = ledgerEntryRepository.findByAccountAccountIdAndCreatedAtBetween(
                account.getAccountId(),
                fromInstant,
                toInstant,
                pageable
        );
        return PageResponse.from(page, TransactionMapper::toEntryResponse);
    }

    @Transactional(readOnly = true)
    public TransactionDtos.TransactionDetailResponse getTransaction(UserPrincipal principal, String reference) {
        BankTransaction transaction = bankTransactionRepository.findWithEntriesByReference(reference)
                .orElseThrow(() -> new NotFoundException("Transaction not found: " + reference));

        boolean owned = transaction.getEntries().stream()
                .map(LedgerEntry::getAccount)
                .filter(Objects::nonNull)
                .anyMatch(account -> account.getOwner() != null && principal.id().equals(account.getOwner().getId()));

        if (!owned) {
            throw new NotFoundException("Transaction not found: " + reference);
        }
        return TransactionMapper.toDetailResponse(transaction);
    }

    private TransactionDtos.TransactionEntryResponse deposit(
            UserPrincipal principal,
            TransactionDtos.MoneyRequest request,
            boolean enforceOwner
    ) {
        BigDecimal amount = requirePositiveAmount(request.amount());
        String idempotencyKey = trimToNull(request.idempotencyKey());

        Account account = lockAccount(request.accountNumber());
        assertOwner(account, principal, enforceOwner);
        assertActive(account, "deposit");

        TransactionDtos.TransactionEntryResponse existing = existingRequest(
                idempotencyKey,
                principal,
                account,
                TransactionType.DEPOSIT
        );
        if (existing != null) {
            return existing;
        }

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        BankTransaction transaction = newTransaction(
                TransactionType.DEPOSIT,
                amount,
                descriptionOrDefault(request.description(), "Cash deposit"),
                idempotencyKey,
                principal.email()
        );
        LedgerEntry entry = newEntry(account, EntryDirection.CREDIT, amount, account.getBalance(), null);
        transaction.addEntry(entry);
        bankTransactionRepository.save(transaction);

        log.info("Deposit {} to account {} by {}", amount, account.getAccountNumber(), principal.email());
        return TransactionMapper.toEntryResponse(entry);
    }

    private TransactionDtos.TransactionEntryResponse withdraw(
            UserPrincipal principal,
            TransactionDtos.MoneyRequest request,
            boolean enforceOwner
    ) {
        BigDecimal amount = requirePositiveAmount(request.amount());
        String idempotencyKey = trimToNull(request.idempotencyKey());

        Account account = lockAccount(request.accountNumber());
        assertOwner(account, principal, enforceOwner);
        assertActive(account, "withdrawal");

        TransactionDtos.TransactionEntryResponse existing = existingRequest(
                idempotencyKey,
                principal,
                account,
                TransactionType.WITHDRAWAL
        );
        if (existing != null) {
            return existing;
        }

        assertSufficientBalance(account, amount);
        assertMinimumBalance(account, amount);
        assertWithinDailyLimit(account, amount);

        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        BankTransaction transaction = newTransaction(
                TransactionType.WITHDRAWAL,
                amount,
                descriptionOrDefault(request.description(), "Cash withdrawal"),
                idempotencyKey,
                principal.email()
        );
        LedgerEntry entry = newEntry(account, EntryDirection.DEBIT, amount, account.getBalance(), null);
        transaction.addEntry(entry);
        bankTransactionRepository.save(transaction);

        log.info("Withdrawal {} from account {} by {}", amount, account.getAccountNumber(), principal.email());
        return TransactionMapper.toEntryResponse(entry);
    }

    private TransactionDtos.TransactionEntryResponse transfer(
            UserPrincipal principal,
            TransactionDtos.TransferRequest request,
            boolean enforceOwner
    ) {
        Long senderNumber = request.senderAccountNumber();
        Long receiverNumber = request.receiverAccountNumber();
        if (senderNumber.equals(receiverNumber)) {
            throw new BusinessRuleException("SAME_ACCOUNT", "Sender and receiver accounts must be different");
        }

        BigDecimal amount = requirePositiveAmount(request.amount());
        String idempotencyKey = trimToNull(request.idempotencyKey());

        Long firstNumber = Math.min(senderNumber, receiverNumber);
        Long secondNumber = Math.max(senderNumber, receiverNumber);
        Account firstLocked = lockAccount(
                firstNumber,
                firstNumber.equals(senderNumber) ? "Sender" : "Receiver"
        );
        Account secondLocked = lockAccount(
                secondNumber,
                secondNumber.equals(senderNumber) ? "Sender" : "Receiver"
        );

        Account sender = senderNumber.equals(firstNumber) ? firstLocked : secondLocked;
        Account receiver = receiverNumber.equals(firstNumber) ? firstLocked : secondLocked;

        assertOwner(sender, principal, enforceOwner);
        assertActive(sender, "transfer");
        assertActive(receiver, "transfer");

        TransactionDtos.TransactionEntryResponse existing = existingRequest(
                idempotencyKey,
                principal,
                sender,
                TransactionType.TRANSFER
        );
        if (existing != null) {
            return existing;
        }

        assertSufficientBalance(sender, amount);
        assertMinimumBalance(sender, amount);
        assertWithinDailyLimit(sender, amount);

        sender.setBalance(sender.getBalance().subtract(amount));
        receiver.setBalance(receiver.getBalance().add(amount));
        accountRepository.save(sender);
        accountRepository.save(receiver);

        String defaultDescription = receiver.getAccountHolderName() == null
                ? "Transfer to account " + maskAccountNumber(receiverNumber)
                : "Transfer to " + receiver.getAccountHolderName();
        BankTransaction transaction = newTransaction(
                TransactionType.TRANSFER,
                amount,
                descriptionOrDefault(request.description(), defaultDescription),
                idempotencyKey,
                principal.email()
        );
        LedgerEntry debit = newEntry(
                sender,
                EntryDirection.DEBIT,
                amount,
                sender.getBalance(),
                receiverNumber
        );
        LedgerEntry credit = newEntry(
                receiver,
                EntryDirection.CREDIT,
                amount,
                receiver.getBalance(),
                senderNumber
        );
        transaction.addEntry(debit);
        transaction.addEntry(credit);
        bankTransactionRepository.save(transaction);

        log.info("Transfer {} from account {} to account {} by {}",
                amount, senderNumber, receiverNumber, principal.email());
        return TransactionMapper.toEntryResponse(debit);
    }

    private TransactionDtos.TransactionEntryResponse existingRequest(
            String idempotencyKey,
            UserPrincipal principal,
            Account account,
            TransactionType expectedType
    ) {
        if (idempotencyKey == null) {
            return null;
        }
        Optional<BankTransaction> existing = bankTransactionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isEmpty()) {
            return null;
        }
        BankTransaction transaction = existing.get();
        if (!Objects.equals(transaction.getInitiatedBy(), principal.email())) {
            throw new IdempotencyConflictException("This idempotency key was already used by another request");
        }
        if (transaction.getType() != expectedType) {
            throw new IdempotencyConflictException("This idempotency key was already used for a different operation");
        }
        LedgerEntry entry = ledgerEntryRepository
                .findFirstByTransactionReferenceAndAccountAccountId(
                        transaction.getReference(),
                        account.getAccountId()
                )
                .orElseThrow(() -> new IdempotencyConflictException(
                        "This idempotency key was already used for a different account"
                ));
        return TransactionMapper.toEntryResponse(entry);
    }

    private Account lockAccount(Long accountNumber) {
        return lockAccount(accountNumber, "Account");
    }

    private Account lockAccount(Long accountNumber, String role) {
        return accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new NotFoundException(
                        role + " account number " + accountNumber + " does not exist. Enter a valid existing account."
                ));
    }

    private Account requireOwnedAccount(Integer accountId, Long ownerId) {
        return accountRepository.findByAccountIdAndOwnerId(accountId, ownerId)
                .orElseThrow(() -> new NotFoundException("Account", accountId));
    }

    private void assertOwner(Account account, UserPrincipal principal, boolean enforceOwner) {
        if (enforceOwner && !account.getOwner().getId().equals(principal.id())) {
            throw new NotFoundException("Account number " + account.getAccountNumber() + " was not found");
        }
    }

    private void assertActive(Account account, String operation) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "ACCOUNT_NOT_ACTIVE",
                    "Account ending " + lastFour(account.getAccountNumber())
                            + " is " + account.getStatus().name().toLowerCase(Locale.ROOT)
                            + " and cannot be used for " + operation
            );
        }
    }

    private void assertSufficientBalance(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient balance in account ending "
                    + lastFour(account.getAccountNumber()));
        }
    }

    private void assertMinimumBalance(Account account, BigDecimal debitAmount) {
        BigDecimal remaining = account.getBalance().subtract(debitAmount);
        BigDecimal minimum = account.getAccountType().minimumBalance();
        if (remaining.compareTo(minimum) < 0) {
            throw new MinimumBalanceException(
                    "Minimum balance for " + account.getAccountType().name() + " is "
                            + minimum.setScale(2).toPlainString() + "; available for withdrawal is "
                            + account.getBalance().subtract(minimum).max(BigDecimal.ZERO).setScale(2).toPlainString()
            );
        }
    }

    private void assertWithinDailyLimit(Account account, BigDecimal amount) {
        BigDecimal limit = bankingProperties.dailyDebitLimit();
        if (limit == null || limit.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        Instant since = LocalDate.now(ZoneId.of(bankingProperties.zoneId()))
                .atStartOfDay(ZoneId.of(bankingProperties.zoneId()))
                .toInstant();
        BigDecimal alreadyDebited = ledgerEntryRepository.sumAmountSince(
                account.getAccountId(),
                EntryDirection.DEBIT,
                TransactionStatus.SUCCESS,
                since
        );
        if (alreadyDebited.add(amount).compareTo(limit) > 0) {
            throw new BusinessRuleException(
                    "DAILY_LIMIT_EXCEEDED",
                    "Daily debit limit is " + limit.setScale(2).toPlainString()
                            + ". Amount already debited today: " + alreadyDebited.setScale(2).toPlainString()
            );
        }
    }

    private BigDecimal requirePositiveAmount(BigDecimal amount) {
        BigDecimal normalized = MoneyUtils.normalize(amount);
        if (!MoneyUtils.isPositive(normalized)) {
            throw new BusinessRuleException("INVALID_AMOUNT", "Amount must be greater than 0");
        }
        return normalized;
    }

    private BankTransaction newTransaction(
            TransactionType type,
            BigDecimal amount,
            String description,
            String idempotencyKey,
            String initiatedBy
    ) {
        BankTransaction transaction = new BankTransaction();
        String reference = ReferenceGenerator.transactionReference();
        while (bankTransactionRepository.findByReference(reference).isPresent()) {
            reference = ReferenceGenerator.transactionReference();
        }
        transaction.setReference(reference);
        transaction.setType(type);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setAmount(amount);
        transaction.setCurrency(bankingProperties.currency());
        transaction.setDescription(description);
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setInitiatedBy(initiatedBy);
        return transaction;
    }

    private LedgerEntry newEntry(
            Account account,
            EntryDirection direction,
            BigDecimal amount,
            BigDecimal balanceAfter,
            Long counterpartyAccountNumber
    ) {
        LedgerEntry entry = new LedgerEntry();
        entry.setAccount(account);
        entry.setDirection(direction);
        entry.setAmount(amount);
        entry.setBalanceAfter(balanceAfter);
        entry.setCounterpartyAccountNumber(counterpartyAccountNumber);
        return entry;
    }

    private static String descriptionOrDefault(String description, String fallback) {
        String value = trimToNull(description);
        return value == null ? fallback : value;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String lastFour(Long accountNumber) {
        String value = String.valueOf(accountNumber);
        return value.length() <= 4 ? value : value.substring(value.length() - 4);
    }

    private static String maskAccountNumber(Long accountNumber) {
        return "ending " + lastFour(accountNumber);
    }
}
