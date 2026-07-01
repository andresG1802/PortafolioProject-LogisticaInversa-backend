package com.logistica.returns.exception;

public class InvalidReturnStatusException extends RuntimeException {
    public InvalidReturnStatusException(String message) {
        super(message);
    }
}
