package com.tekkeyah.model.DTO;

/** PUT /api/account/{id}/profile body. "countryCode" is the dial code, e.g. "+20". */
public record UpdateProfileRequest(String fullName, String email, String countryCode, String phone) {
}
