package com.tekkeyah.model.DTO;

import com.tekkeyah.model.enums.PaymentMethod;

/**
 * paymentMethod is only needed when the event has a ticket price.
 * The card fields are only for CARD. The full card number is never sent here.
 */
public record RegisterRequest(int userId, PaymentMethod paymentMethod, String cardToken, String cardLastFour) {
}