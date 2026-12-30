package com.bank.util;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResponseStructure<T> {

    private int statusCode;
    private boolean success;
    private String message;
    private T data;
    private Instant timestamp;

    public static <T> ResponseEntity<ResponseStructure<T>> of(HttpStatus status, String message, T data) {
        ResponseStructure<T> body = new ResponseStructure<>();
        body.setStatusCode(status.value());
        body.setSuccess(status.is2xxSuccessful());
        body.setMessage(message);
        body.setData(data);
        body.setTimestamp(Instant.now());
        return ResponseEntity.status(status).body(body);
    }

    public static <T> ResponseEntity<ResponseStructure<T>> ok(String message, T data) {
        return of(HttpStatus.OK, message, data);
    }

    public static <T> ResponseEntity<ResponseStructure<T>> created(String message, T data) {
        return of(HttpStatus.CREATED, message, data);
    }
}
