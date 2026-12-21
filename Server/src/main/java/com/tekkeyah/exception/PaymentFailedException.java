package com.tekkeyah.exception;

/**
 * Thrown by DonationServiceFacade when the PaymentStrategy refuses the charge.
 * GlobalExceptionHandler turns it into HTTP 402. The donation is not recorded.
 */
public class PaymentFailedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PaymentFailedException(String message) {
        super(message);
    }
}
