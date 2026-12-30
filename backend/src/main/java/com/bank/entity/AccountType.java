package com.bank.entity;

import java.math.BigDecimal;

public enum AccountType {

    SAVING(new BigDecimal("1000.00"), new BigDecimal("3.50")),
    CURRENT(new BigDecimal("5000.00"), new BigDecimal("0.00")),
    FIXED_DEPOSIT(new BigDecimal("10000.00"), new BigDecimal("7.00"));

    private final BigDecimal minimumBalance;
    private final BigDecimal interestRate;

    AccountType(BigDecimal minimumBalance, BigDecimal interestRate) {
        this.minimumBalance = minimumBalance;
        this.interestRate = interestRate;
    }

    public BigDecimal minimumBalance() {
        return minimumBalance;
    }

    public BigDecimal interestRate() {
        return interestRate;
    }
}
