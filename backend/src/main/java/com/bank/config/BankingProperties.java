package com.bank.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.banking")
public record BankingProperties(String currency, String zoneId, BigDecimal dailyDebitLimit) {
}
