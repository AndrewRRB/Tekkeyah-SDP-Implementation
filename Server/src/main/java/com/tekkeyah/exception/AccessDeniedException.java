package com.tekkeyah.exception;

/**
 * "We know who you are, but this is not yours": thrown by UserServiceProxy.
 * GlobalExceptionHandler turns it into HTTP 403.
 */
public class AccessDeniedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccessDeniedException(String message) {
        super(message);
    }
}
