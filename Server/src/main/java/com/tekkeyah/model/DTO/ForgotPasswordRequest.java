package com.tekkeyah.model.DTO;

/** POST /api/auth/forgot-password body. */
public record ForgotPasswordRequest(String email) {
}
