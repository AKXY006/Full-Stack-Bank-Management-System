package com.bank.exception;

import org.springframework.http.HttpStatus;

public class ConcurrentUpdateException extends ApiException {

    public ConcurrentUpdateException(String message) {
        super(HttpStatus.CONFLICT, "CONCURRENT_UPDATE", message);
    }
}
