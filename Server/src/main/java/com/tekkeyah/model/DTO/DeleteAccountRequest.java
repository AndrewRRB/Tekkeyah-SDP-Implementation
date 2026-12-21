package com.tekkeyah.model.DTO;

/** DELETE /api/account/{id} body: the password confirms the deletion. */
public record DeleteAccountRequest(String password) {
}
