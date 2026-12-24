package com.tekkeyah.model.DTO;

/** PUT /api/account/{id}/password body. */
public record ChangePasswordRequest(String currentPassword, String newPassword) {
}
