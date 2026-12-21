package com.tekkeyah.model.DTO;

/** POST /api/donations/tax-documents body. */
public record TaxDocumentRequest(Integer userId, Integer year) {
}
