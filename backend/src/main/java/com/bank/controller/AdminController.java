package com.bank.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bank.dto.AccountDtos;
import com.bank.dto.AdminDtos;
import com.bank.dto.PageResponse;
import com.bank.dto.TransactionDtos;
import com.bank.entity.AccountStatus;
import com.bank.entity.AccountType;
import com.bank.security.UserPrincipal;
import com.bank.service.AccountService;
import com.bank.service.AdminService;
import com.bank.service.TransactionService;
import com.bank.util.ResponseStructure;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final AccountService accountService;
    private final TransactionService transactionService;

    @GetMapping("/customers")
    public ResponseEntity<ResponseStructure<PageResponse<AdminDtos.CustomerResponse>>> listCustomers(
            @RequestParam(required = false) String query,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseStructure.ok("Customers fetched", adminService.listCustomers(query, pageable));
    }

    @GetMapping("/customers/{userId}")
    public ResponseEntity<ResponseStructure<AdminDtos.CustomerResponse>> getCustomer(@PathVariable Long userId) {
        return ResponseStructure.ok("Customer fetched", adminService.getCustomer(userId));
    }

    @PatchMapping("/customers/{userId}/status")
    public ResponseEntity<ResponseStructure<AdminDtos.CustomerResponse>> updateCustomerStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId,
            @Valid @RequestBody AdminDtos.UpdateUserStatusRequest request
    ) {
        return ResponseStructure.ok(
                "Customer status updated",
                adminService.updateCustomerStatus(principal, userId, request.status())
        );
    }

    @PatchMapping("/customers/{userId}/role")
    public ResponseEntity<ResponseStructure<AdminDtos.CustomerResponse>> updateCustomerRole(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId,
            @Valid @RequestBody AdminDtos.UpdateUserRoleRequest request
    ) {
        return ResponseStructure.ok(
                "Customer role updated",
                adminService.updateCustomerRole(principal, userId, request.role())
        );
    }

    @GetMapping("/accounts")
    public ResponseEntity<ResponseStructure<PageResponse<AccountDtos.AccountResponse>>> listAccounts(
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) AccountType accountType,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseStructure.ok(
                "Accounts fetched",
                adminService.listAccounts(status, accountType, pageable)
        );
    }

    @PatchMapping("/accounts/{accountId}/status")
    public ResponseEntity<ResponseStructure<AccountDtos.AccountResponse>> updateAccountStatus(
            @PathVariable Integer accountId,
            @Valid @RequestBody AccountDtos.UpdateAccountStatusRequest request
    ) {
        return ResponseStructure.ok(
                "Account status updated",
                accountService.updateStatus(accountId, request.status())
        );
    }

    @PostMapping("/accounts/deposit")
    public ResponseEntity<ResponseStructure<TransactionDtos.TransactionEntryResponse>> deposit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TransactionDtos.MoneyRequest request
    ) {
        return ResponseStructure.ok(
                "Deposit posted",
                transactionService.depositAsAdmin(principal, request)
        );
    }

    @PostMapping("/accounts/withdraw")
    public ResponseEntity<ResponseStructure<TransactionDtos.TransactionEntryResponse>> withdraw(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TransactionDtos.MoneyRequest request
    ) {
        return ResponseStructure.ok(
                "Withdrawal posted",
                transactionService.withdrawAsAdmin(principal, request)
        );
    }

    @PostMapping("/transfers")
    public ResponseEntity<ResponseStructure<TransactionDtos.TransactionEntryResponse>> transfer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TransactionDtos.TransferRequest request
    ) {
        return ResponseStructure.ok(
                "Transfer posted",
                transactionService.transferAsAdmin(principal, request)
        );
    }

    @GetMapping("/transactions")
    public ResponseEntity<ResponseStructure<PageResponse<TransactionDtos.TransactionDetailResponse>>> listTransactions(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseStructure.ok("Transactions fetched", adminService.listTransactions(pageable));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ResponseStructure<AdminDtos.AdminDashboardResponse>> dashboard() {
        return ResponseStructure.ok("Admin dashboard fetched", adminService.dashboard());
    }
}
