package com.bank.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class BeneficiaryDtos {

    private BeneficiaryDtos() {
    }

    public record CreateBeneficiaryRequest(
            @NotBlank(message = "Beneficiary name is required")
            @Size(max = 100, message = "Beneficiary name must not exceed 100 characters")
            String name,

            @NotNull(message = "Account number is required")
            @Positive(message = "Account number must be positive")
            Long accountNumber,

            @Size(max = 150, message = "Bank name must not exceed 150 characters")
            String bankName,

            @Size(max = 50, message = "Nickname must not exceed 50 characters")
            String nickname
    ) {
    }

    public record UpdateBeneficiaryRequest(
            @NotBlank(message = "Beneficiary name is required")
            @Size(max = 100, message = "Beneficiary name must not exceed 100 characters")
            String name,

            @Size(max = 150, message = "Bank name must not exceed 150 characters")
            String bankName,

            @Size(max = 50, message = "Nickname must not exceed 50 characters")
            String nickname
    ) {
    }

    public record BeneficiaryResponse(
            Long id,
            String name,
            Long accountNumber,
            String bankName,
            String nickname,
            Instant createdAt
    ) {
    }
}
