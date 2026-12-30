package com.bank.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.config.BankingProperties;
import com.bank.dto.DashboardDtos;
import com.bank.dto.TransactionDtos;
import com.bank.entity.Account;
import com.bank.entity.AccountStatus;
import com.bank.entity.EntryDirection;
import com.bank.entity.TransactionStatus;
import com.bank.mapper.TransactionMapper;
import com.bank.repository.AccountRepository;
import com.bank.repository.LedgerEntryRepository;
import com.bank.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final BankingProperties bankingProperties;

    @Transactional(readOnly = true)
    public DashboardDtos.DashboardSummaryResponse summary(UserPrincipal principal) {
        ZoneId zone = ZoneId.of(bankingProperties.zoneId());
        Instant monthStart = LocalDate.now(zone).withDayOfMonth(1).atStartOfDay(zone).toInstant();

        List<Account> accounts = accountRepository.findByOwnerIdOrderByCreatedAtDesc(principal.id());
        long activeAccounts = accounts.stream().filter(account -> account.getStatus() == AccountStatus.ACTIVE).count();

        List<TransactionDtos.TransactionEntryResponse> recent = ledgerEntryRepository
                .findTop10ByAccountOwnerIdOrderByCreatedAtDesc(principal.id())
                .stream()
                .limit(5)
                .map(TransactionMapper::toEntryResponse)
                .toList();

        return new DashboardDtos.DashboardSummaryResponse(
                accountRepository.totalBalanceByOwnerId(principal.id(), AccountStatus.CLOSED),
                accounts.size(),
                activeAccounts,
                ledgerEntryRepository.sumOwnerAmountSince(
                        principal.id(), EntryDirection.CREDIT, TransactionStatus.SUCCESS, monthStart),
                ledgerEntryRepository.sumOwnerAmountSince(
                        principal.id(), EntryDirection.DEBIT, TransactionStatus.SUCCESS, monthStart),
                recent
        );
    }
}
