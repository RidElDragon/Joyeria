package com.example.joyeria.exception;

public class JoyaException extends Exception {
    public JoyaException(String message) {
        super(message);
    }

    public JoyaException(String message, Throwable cause) {
        super(message, cause);
    }
}
