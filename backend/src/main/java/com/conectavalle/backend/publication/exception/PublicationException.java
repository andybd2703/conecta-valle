package com.conectavalle.backend.publication.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class PublicationException extends RuntimeException {

    private final HttpStatus status;

    public PublicationException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
