package com.tekkeyah.exception;

/**
 * Thrown by the donation and event facades when the PaymentStrategy refuses the charge.
 * GlobalExceptionHandler turns it into HTTP 402. Nothing is recorded.
 */
public class PaymentFailedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The pages show this text to the user as it is. */
    public PaymentFailedException() {
        super("The payment was declined and nothing was charged. Try again, or use another card.");
    }
}
