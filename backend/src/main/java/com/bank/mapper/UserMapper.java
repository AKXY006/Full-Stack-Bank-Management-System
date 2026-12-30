package com.bank.mapper;

import com.bank.dto.AdminDtos;
import com.bank.dto.AuthDtos;
import com.bank.entity.AppUser;

public final class UserMapper {

    private UserMapper() {
    }

    public static AuthDtos.UserResponse toResponse(AppUser user) {
        return new AuthDtos.UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }

    public static AdminDtos.CustomerResponse toCustomer(AppUser user, long accountCount) {
        return new AdminDtos.CustomerResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt(),
                user.getLastLoginAt(),
                accountCount
        );
    }
}
