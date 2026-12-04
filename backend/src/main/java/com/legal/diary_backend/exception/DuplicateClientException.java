package com.legal.diary_backend.exception;

public class DuplicateClientException extends RuntimeException {

    public DuplicateClientException(String message) {
        super(message);
    }
}
