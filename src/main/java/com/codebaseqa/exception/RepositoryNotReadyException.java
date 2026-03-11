package com.codebaseqa.exception;

public class RepositoryNotReadyException extends RuntimeException {
    public RepositoryNotReadyException(String message) {
        super(message);
    }
}
