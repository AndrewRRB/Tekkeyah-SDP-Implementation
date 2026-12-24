package com.tekkeyah.model.DTO;

import java.util.List;

/**
 * Body of POST /api/donations/{monetary|meal|in-kind}. The endpoint decides
 * the DonationType; each type reads only its own fields:
 *   all       : donorId (user id of the donor), beneficiaryId (user id, optional)
 *   monetary  : amount, paymentMethod (CASH | CARD | CHECK, default CARD),
 *               cardToken, cardLastFour (CARD only; never the full card number),
 *               fundraiserId (event id of an open fundraiser, optional)
 *   meal      : mealName, mealWeight (kg), mealCost
 *   in-kind   : items, estimatedValue
 */
public record DonationRequest(
        Integer donorId,
        Integer beneficiaryId,
        Double amount,
        String paymentMethod,
        String mealName,
        Double mealWeight,
        Double mealCost,
        List<String> items,
        Double estimatedValue,
        String cardToken,
        String cardLastFour,
        Integer fundraiserId) {
}
