package com.bank.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import com.bank.entity.AccountStatus;
import com.bank.entity.AccountType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class AccountDtos {

    private AccountDtos() {
    }

    public record OpenAccountRequest(
            @NotBlank(message = "Account type is required")
            String accountType,

            @NotNull(message = "Initial deposit is required")
            @DecimalMin(value = "0.01", message = "Initial deposit must be greater than 0")
            @Digits(integer = 15, fraction = 2, message = "Initial deposit must have at most 2 decimal places")
            BigDecimal initialDeposit
    ) {
    }

    public record AccountResponse(
            Integer accountId,
            Long accountNumber,
            String accountHolderName,
            AccountType accountType,
            AccountStatus status,
            BigDecimal balance,
            String currency,
            BigDecimal interestRate,
            Integer bankId,
            String bankName,
            String branchName,
            String ifscCode,
            Instant openedAt,
            Instant closedAt
    ) {
    }

    public record AccountSummaryResponse(
            BigDecimal totalBalance,
            long accountCount,
            long activeAccountCount,
            Map<AccountType, Long> accountsByType
    ) {
    }

    public record UpdateAccountStatusRequest(
            @NotNull(message = "Account status is required")
            AccountStatus status
    ) {
    }

    public record RecipientLookupResponse(
            Long accountNumber,
            String accountHolderName,
            AccountType accountType,
            AccountStatus status,
            String bankName,
            String branchName,
            String ifscCode
    ) {
    }
}
