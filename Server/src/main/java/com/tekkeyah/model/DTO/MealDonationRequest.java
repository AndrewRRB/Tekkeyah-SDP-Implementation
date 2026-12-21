package com.tekkeyah.model.DTO;

/**
 * POST /api/donations/meal body.
 * beneficiaryId: user id of the beneficiary; null = general fund. Mirrors MealDonation: name, mealWeight (kg),
 * mealCost (the donation's value).
 */
public record MealDonationRequest(Integer userId, String name, double mealWeight, double mealCost,
                                  Integer beneficiaryId) {
}
