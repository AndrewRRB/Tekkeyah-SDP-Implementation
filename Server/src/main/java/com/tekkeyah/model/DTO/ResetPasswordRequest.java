package com.tekkeyah.model.DTO;

/** POST /api/auth/reset-password body. "code" is the 6 digits sent by forgot-password. */
public record ResetPasswordRequest(String email, String code, String newPassword) {
}
