package com.tekkeyah.exception;

/**
 * "We do not know who you are": the login token is missing or unknown,
 * or its account no longer exists. GlobalExceptionHandler turns it into HTTP 401.
 */
public class UnauthorizedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnauthorizedException(String message) {
        super(message);
    }
}
