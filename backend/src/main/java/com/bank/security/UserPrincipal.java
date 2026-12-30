package com.bank.security;

import java.security.Principal;

import com.bank.entity.Role;

public record UserPrincipal(Long id, String email, String fullName, Role role) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
