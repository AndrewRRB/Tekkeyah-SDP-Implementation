package com.tekkeyah.model.DTO;

/** One entry of GET /api/donations/beneficiaries: the beneficiary's user id and name. */
public record BeneficiaryOption(int userId, String name) {
}
