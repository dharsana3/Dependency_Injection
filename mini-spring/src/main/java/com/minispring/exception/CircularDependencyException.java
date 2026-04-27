package com.minispring.exception;

public class CircularDependencyException extends MiniSpringException {
    public CircularDependencyException(String message) {
        super(message);
    }
}

