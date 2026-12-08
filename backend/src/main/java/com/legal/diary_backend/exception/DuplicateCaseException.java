package com.legal.diary_backend.exception;

public class DuplicateCaseException extends RuntimeException {

    public DuplicateCaseException(String message) {
        super(message);
    }
}
