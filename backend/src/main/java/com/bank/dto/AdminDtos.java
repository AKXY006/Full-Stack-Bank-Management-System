package com.bank.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.bank.entity.Role;
import com.bank.entity.UserStatus;

import jakarta.validation.constraints.NotNull;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record CustomerResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            Role role,
            UserStatus status,
            Instant createdAt,
            Instant lastLoginAt,
            long accountCount
    ) {
    }

    public record UpdateUserStatusRequest(
            @NotNull(message = "User status is required")
            UserStatus status
    ) {
    }

    public record UpdateUserRoleRequest(
            @NotNull(message = "Role is required")
            Role role
    ) {
    }

    public record AdminDashboardResponse(
            long totalCustomers,
            long activeCustomers,
            long totalAccounts,
            BigDecimal totalDeposits,
            long transactionsToday,
            BigDecimal transferVolumeToday
    ) {
    }
}
