package com.minispring.exception;

/**
 * Base runtime exception for the Mini Spring container.
 */
public class MiniSpringException extends RuntimeException {
    public MiniSpringException(String message) {
        super(message);
    }

    public MiniSpringException(String message, Throwable cause) {
        super(message, cause);
    }
}

