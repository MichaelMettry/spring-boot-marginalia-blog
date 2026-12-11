package dev.marginalia.exception;

/** The caller is authenticated but not allowed to do this (HTTP 403). */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
