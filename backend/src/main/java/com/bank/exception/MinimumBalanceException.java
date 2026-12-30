package com.bank.exception;

import org.springframework.http.HttpStatus;

public class MinimumBalanceException extends ApiException {

    public MinimumBalanceException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "MINIMUM_BALANCE", message);
    }
}
