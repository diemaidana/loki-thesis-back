package com.loki.tesis.auth.exception;

public class PasswordChangeLockedException extends RuntimeException {
    public PasswordChangeLockedException(String message) {
        super(message);
    }
}
