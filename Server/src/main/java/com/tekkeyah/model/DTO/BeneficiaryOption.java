package com.tekkeyah.model.DTO;

/** One choice in the donation form's beneficiary picker: name only, no contact details or needs. */
public record BeneficiaryOption(int userId, String name) {
}
