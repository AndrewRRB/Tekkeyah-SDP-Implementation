package com.tekkeyah.exception;

/** The caller is not allowed to do this. GlobalExceptionHandler turns it into an HTTP 403. */
public class ForbiddenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ForbiddenException(String message) {
        super(message);
    }
}
