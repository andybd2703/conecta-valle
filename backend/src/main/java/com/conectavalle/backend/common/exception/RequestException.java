package com.conectavalle.backend.common.exception;

import lombok.Getter;

import org.springframework.http.HttpStatus;

@Getter
public class RequestException extends RuntimeException {

    private final HttpStatus status;

    public RequestException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
