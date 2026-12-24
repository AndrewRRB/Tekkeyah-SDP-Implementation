package com.tekkeyah.model.DTO;

/** paymentMethod (CASH | CARD | CHECK) is only needed when the event has a ticket price. */
public record RegisterRequest(int userId, String paymentMethod) {
}