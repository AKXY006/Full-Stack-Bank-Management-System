package com.bank.mapper;

import com.bank.dto.AccountDtos;
import com.bank.entity.Account;
import com.bank.entity.Bank;

public final class AccountMapper {

    private AccountMapper() {
    }

    public static AccountDtos.AccountResponse toResponse(Account account) {
        Bank bank = account.getBank();
        return new AccountDtos.AccountResponse(
                account.getAccountId(),
                account.getAccountNumber(),
                account.getAccountHolderName(),
                account.getAccountType(),
                account.getStatus(),
                account.getBalance(),
                account.getCurrency(),
                account.getInterestRate(),
                bank == null ? null : bank.getBankId(),
                bank == null ? null : bank.getBankName(),
                bank == null ? null : bank.getBranchName(),
                bank == null ? null : bank.getIfscCode(),
                account.getCreatedAt(),
                account.getClosedAt()
        );
    }
}
