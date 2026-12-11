package dev.marginalia.exception;

/** The resource does not exist, or the caller is not allowed to know that it does (HTTP 404). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
