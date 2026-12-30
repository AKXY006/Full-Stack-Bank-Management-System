package com.bank.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.bank.entity.EntryDirection;
import com.bank.entity.TransactionStatus;
import com.bank.entity.TransactionType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class TransactionDtos {

    private TransactionDtos() {
    }

    public record MoneyRequest(
            @NotNull(message = "Account number is required")
            @Positive(message = "Account number must be positive")
            Long accountNumber,

            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
            @Digits(integer = 15, fraction = 2, message = "Amount must have at most 2 decimal places")
            BigDecimal amount,

            @Size(max = 64, message = "Idempotency key must not exceed 64 characters")
            String idempotencyKey,

            @Size(max = 255, message = "Description must not exceed 255 characters")
            String description
    ) {
    }

    public record TransferRequest(
            @NotNull(message = "Sender account number is required")
            @Positive(message = "Sender account number must be positive")
            Long senderAccountNumber,

            @NotNull(message = "Receiver account number is required")
            @Positive(message = "Receiver account number must be positive")
            Long receiverAccountNumber,

            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
            @Digits(integer = 15, fraction = 2, message = "Amount must have at most 2 decimal places")
            BigDecimal amount,

            @Size(max = 64, message = "Idempotency key must not exceed 64 characters")
            String idempotencyKey,

            @Size(max = 255, message = "Description must not exceed 255 characters")
            String description
    ) {
    }

    public record TransactionParty(
            Long accountNumber,
            String name,
            String bankName,
            String branchName,
            String ifscCode
    ) {
    }

    public record TransactionEntryResponse(
            Long entryId,
            String reference,
            TransactionType type,
            TransactionStatus status,
            EntryDirection direction,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String currency,
            String description,
            Long counterpartyAccountNumber,
            Long accountNumber,
            String accountHolderName,
            String bankName,
            String branchName,
            String counterpartyName,
            String counterpartyBankName,
            String counterpartyBranchName,
            TransactionParty sender,
            TransactionParty receiver,
            Instant occurredAt
    ) {
    }

    public record TransactionDetailResponse(
            String reference,
            TransactionType type,
            TransactionStatus status,
            BigDecimal amount,
            String currency,
            String description,
            String initiatedBy,
            Instant createdAt,
            TransactionParty sender,
            TransactionParty receiver,
            List<TransactionEntryResponse> entries
    ) {
    }
}
