package com.bank.dto;

import java.time.Instant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class BankDtos {

    private BankDtos() {
    }

    public record AddressRequest(
            @NotBlank(message = "Street is required")
            @Size(max = 255)
            String street,

            @NotBlank(message = "City is required")
            @Size(max = 100)
            String city,

            @NotBlank(message = "State is required")
            @Size(max = 100)
            String state,

            @NotBlank(message = "Pincode is required")
            @Pattern(regexp = "\\d{6}", message = "Pincode must be exactly 6 digits")
            String pincode
    ) {
    }

    public record CreateBankRequest(
            @NotBlank(message = "Bank name is required")
            @Size(max = 150)
            String bankName,

            @NotBlank(message = "IFSC code is required")
            @Pattern(
                    regexp = "(?i)^[A-Z]{4}0[A-Z0-9]{6}$",
                    message = "IFSC code must be 11 characters, for example BNKL0000001"
            )
            String ifscCode,

            @NotBlank(message = "Branch name is required")
            @Size(max = 150)
            String branchName,

            @NotBlank(message = "Contact number is required")
            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Contact number must be a valid 10-digit mobile number")
            String contactNumber,

            @Email(message = "Enter a valid email address")
            @Size(max = 254)
            String email,

            @NotNull(message = "Address is required")
            @Valid
            AddressRequest address
    ) {
    }

    public record UpdateBankRequest(
            @Size(max = 150)
            String bankName,

            @Size(max = 150)
            String branchName,

            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Contact number must be a valid 10-digit mobile number")
            String contactNumber,

            @Email(message = "Enter a valid email address")
            @Size(max = 254)
            String email,

            Boolean active,

            @Valid
            AddressRequest address
    ) {
    }

    public record AddressResponse(
            Integer addressId,
            String street,
            String city,
            String state,
            String pincode
    ) {
    }

    public record BankResponse(
            Integer bankId,
            String bankName,
            String ifscCode,
            String branchName,
            String contactNumber,
            String email,
            boolean active,
            AddressResponse address,
            Instant createdAt
    ) {
    }
}
