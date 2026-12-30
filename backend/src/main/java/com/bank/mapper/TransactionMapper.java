package com.bank.mapper;

import java.util.List;
import java.util.Objects;

import com.bank.dto.TransactionDtos;
import com.bank.entity.Account;
import com.bank.entity.Bank;
import com.bank.entity.BankTransaction;
import com.bank.entity.EntryDirection;
import com.bank.entity.LedgerEntry;
import com.bank.entity.TransactionType;

public final class TransactionMapper {

    private TransactionMapper() {
    }

    public static TransactionDtos.TransactionEntryResponse toEntryResponse(LedgerEntry entry) {
        BankTransaction transaction = entry.getTransaction();
        Account account = entry.getAccount();
        TransactionDtos.TransactionParty sender = resolveSender(transaction, entry);
        TransactionDtos.TransactionParty receiver = resolveReceiver(transaction, entry);
        TransactionDtos.TransactionParty counterparty =
                entry.getDirection() == EntryDirection.DEBIT ? receiver : sender;
        Bank bank = account == null ? null : account.getBank();
        return new TransactionDtos.TransactionEntryResponse(
                entry.getId(),
                transaction.getReference(),
                transaction.getType(),
                transaction.getStatus(),
                entry.getDirection(),
                entry.getAmount(),
                entry.getBalanceAfter(),
                transaction.getCurrency(),
                transaction.getDescription(),
                entry.getCounterpartyAccountNumber(),
                account == null ? null : account.getAccountNumber(),
                account == null ? null : account.getAccountHolderName(),
                bank == null ? null : bank.getBankName(),
                bank == null ? null : bank.getBranchName(),
                counterparty == null ? null : counterparty.name(),
                counterparty == null ? null : counterparty.bankName(),
                counterparty == null ? null : counterparty.branchName(),
                sender,
                receiver,
                entry.getCreatedAt()
        );
    }

    public static TransactionDtos.TransactionDetailResponse toDetailResponse(BankTransaction transaction) {
        List<TransactionDtos.TransactionEntryResponse> entries = transaction.getEntries().stream()
                .map(TransactionMapper::toEntryResponse)
                .toList();
        TransactionDtos.TransactionEntryResponse first = entries.isEmpty() ? null : entries.get(0);
        return new TransactionDtos.TransactionDetailResponse(
                transaction.getReference(),
                transaction.getType(),
                transaction.getStatus(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getDescription(),
                transaction.getInitiatedBy(),
                transaction.getCreatedAt(),
                first == null ? null : first.sender(),
                first == null ? null : first.receiver(),
                entries
        );
    }

    public static TransactionDtos.TransactionParty toParty(Account account) {
        if (account == null) {
            return null;
        }
        Bank bank = account.getBank();
        return new TransactionDtos.TransactionParty(
                account.getAccountNumber(),
                account.getAccountHolderName(),
                bank == null ? null : bank.getBankName(),
                bank == null ? null : bank.getBranchName(),
                bank == null ? null : bank.getIfscCode()
        );
    }

    private static TransactionDtos.TransactionParty resolveSender(BankTransaction transaction, LedgerEntry entry) {
        TransactionType type = transaction.getType();
        Account account = referenceAccount(transaction, entry);
        return switch (type) {
            case TRANSFER -> toParty(accountForDirection(transaction, EntryDirection.DEBIT, account));
            case DEPOSIT -> externalParty("Cash Deposit", account);
            case ACCOUNT_OPENING -> externalParty("Initial Deposit", account);
            case WITHDRAWAL, FEE -> toParty(account);
            case REVERSAL -> entry.getDirection() == EntryDirection.CREDIT
                    ? externalParty("Bank Reversal", account)
                    : toParty(account);
        };
    }

    private static TransactionDtos.TransactionParty resolveReceiver(BankTransaction transaction, LedgerEntry entry) {
        TransactionType type = transaction.getType();
        Account account = referenceAccount(transaction, entry);
        return switch (type) {
            case TRANSFER -> toParty(accountForDirection(transaction, EntryDirection.CREDIT, account));
            case DEPOSIT, ACCOUNT_OPENING -> toParty(accountForDirection(transaction, EntryDirection.CREDIT, account));
            case WITHDRAWAL -> externalParty("Cash Withdrawal", account);
            case FEE -> externalParty("Bank Charges", account);
            case REVERSAL -> entry.getDirection() == EntryDirection.CREDIT
                    ? toParty(account)
                    : externalParty("Bank Reversal", account);
        };
    }

    private static Account referenceAccount(BankTransaction transaction, LedgerEntry entry) {
        if (entry.getAccount() != null) {
            return entry.getAccount();
        }
        return transaction.getEntries().stream()
                .map(LedgerEntry::getAccount)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private static Account accountForDirection(
            BankTransaction transaction,
            EntryDirection direction,
            Account fallback
    ) {
        return transaction.getEntries().stream()
                .filter(candidate -> candidate.getDirection() == direction)
                .map(LedgerEntry::getAccount)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(fallback);
    }

    private static TransactionDtos.TransactionParty externalParty(String name, Account reference) {
        Bank bank = reference == null ? null : reference.getBank();
        return new TransactionDtos.TransactionParty(
                null,
                name,
                bank == null ? "Bankly Bank" : bank.getBankName(),
                bank == null ? "Main Branch" : bank.getBranchName(),
                bank == null ? null : bank.getIfscCode()
        );
    }
}
