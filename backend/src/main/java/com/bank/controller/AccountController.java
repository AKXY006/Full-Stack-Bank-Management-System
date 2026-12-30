package com.bank.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bank.dto.AccountDtos;
import com.bank.dto.PageResponse;
import com.bank.dto.TransactionDtos;
import com.bank.security.UserPrincipal;
import com.bank.service.AccountService;
import com.bank.service.TransactionService;
import com.bank.util.ResponseStructure;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final TransactionService transactionService;

    @PostMapping("/{bankId}")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountResponse>> openAccount(
            @PathVariable Integer bankId,
            @Valid @RequestBody AccountDtos.OpenAccountRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.created(
                "Account opened successfully",
                accountService.openAccount(principal, bankId, request)
        );
    }

    @GetMapping
    public ResponseEntity<ResponseStructure<List<AccountDtos.AccountResponse>>> listAccounts(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.ok("Accounts fetched", accountService.listAccounts(principal));
    }

    @GetMapping("/pagination")
    public ResponseEntity<ResponseStructure<PageResponse<AccountDtos.AccountResponse>>> listAccountsPaginated(
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseStructure.ok("Accounts fetched", accountService.listAccounts(principal, pageable));
    }

    @GetMapping("/summary")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountSummaryResponse>> accountSummary(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.ok("Account summary fetched", accountService.summary(principal));
    }

    @GetMapping("/lookup")
    public ResponseEntity<ResponseStructure<AccountDtos.RecipientLookupResponse>> lookupRecipient(
            @RequestParam Long accountNumber
    ) {
        return ResponseStructure.ok("Recipient account fetched", accountService.lookupRecipient(accountNumber));
    }

    @GetMapping("/{accountId}")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountResponse>> getAccount(
            @PathVariable Integer accountId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.ok("Account fetched", accountService.getAccount(principal, accountId));
    }

    @DeleteMapping("/{accountId}")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountResponse>> closeAccount(
            @PathVariable Integer accountId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.ok("Account closed", accountService.closeAccount(principal, accountId));
    }

    @GetMapping("/{accountId}/transactions")
    public ResponseEntity<ResponseStructure<PageResponse<TransactionDtos.TransactionEntryResponse>>> accountTransactions(
            @PathVariable Integer accountId,
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseStructure.ok(
                "Account transactions fetched",
                transactionService.accountTransactions(principal, accountId, pageable)
        );
    }

    @GetMapping("/{accountId}/statement")
    public ResponseEntity<ResponseStructure<PageResponse<TransactionDtos.TransactionEntryResponse>>> statement(
            @PathVariable Integer accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseStructure.ok(
                "Account statement fetched",
                transactionService.statement(principal, accountId, from, to, pageable)
        );
    }

    @PatchMapping("/deposit/{accountNumber}/{amount}")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountResponse>> deposit(
            @PathVariable Long accountNumber,
            @PathVariable BigDecimal amount,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        transactionService.deposit(
                principal,
                new TransactionDtos.MoneyRequest(accountNumber, amount, null, null)
        );
        return ResponseStructure.ok(
                "Amount deposited successfully",
                accountService.getAccountByNumber(principal, accountNumber)
        );
    }

    @PatchMapping("/withdraw/{accountNumber}/{amount}")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountResponse>> withdraw(
            @PathVariable Long accountNumber,
            @PathVariable BigDecimal amount,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        transactionService.withdraw(
                principal,
                new TransactionDtos.MoneyRequest(accountNumber, amount, null, null)
        );
        return ResponseStructure.ok(
                "Amount withdrawn successfully",
                accountService.getAccountByNumber(principal, accountNumber)
        );
    }

    @PatchMapping("/transfer/{senderAccountNumber}/{receiverAccountNumber}/{amount}")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountResponse>> transfer(
            @PathVariable Long senderAccountNumber,
            @PathVariable Long receiverAccountNumber,
            @PathVariable BigDecimal amount,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        transactionService.transfer(
                principal,
                new TransactionDtos.TransferRequest(
                        senderAccountNumber,
                        receiverAccountNumber,
                        amount,
                        null,
                        null
                )
        );
        return ResponseStructure.ok(
                "Transfer successful",
                accountService.getAccountByNumber(principal, senderAccountNumber)
        );
    }
}
