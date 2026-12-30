package com.bank.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.dto.PageResponse;
import com.bank.dto.TransactionDtos;
import com.bank.security.UserPrincipal;
import com.bank.service.TransactionService;
import com.bank.util.ResponseStructure;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/deposit")
    public ResponseEntity<ResponseStructure<TransactionDtos.TransactionEntryResponse>> deposit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TransactionDtos.MoneyRequest request
    ) {
        return ResponseStructure.ok("Amount deposited successfully", transactionService.deposit(principal, request));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<ResponseStructure<TransactionDtos.TransactionEntryResponse>> withdraw(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TransactionDtos.MoneyRequest request
    ) {
        return ResponseStructure.ok("Amount withdrawn successfully", transactionService.withdraw(principal, request));
    }

    @PostMapping("/transfer")
    public ResponseEntity<ResponseStructure<TransactionDtos.TransactionEntryResponse>> transfer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TransactionDtos.TransferRequest request
    ) {
        return ResponseStructure.ok("Transfer successful", transactionService.transfer(principal, request));
    }

    @GetMapping
    public ResponseEntity<ResponseStructure<PageResponse<TransactionDtos.TransactionEntryResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseStructure.ok("Transactions fetched", transactionService.listTransactions(principal, pageable));
    }

    @GetMapping("/{reference}")
    public ResponseEntity<ResponseStructure<TransactionDtos.TransactionDetailResponse>> get(
            @PathVariable String reference,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.ok(
                "Transaction fetched",
                transactionService.getTransaction(principal, reference)
        );
    }
}
