package com.tekkeyah.model.DTO;

import com.tekkeyah.model.enums.PaymentMethod;

/** paymentMethod is only needed when the event has a ticket price. */
public record RegisterRequest(int userId, PaymentMethod paymentMethod) {
}