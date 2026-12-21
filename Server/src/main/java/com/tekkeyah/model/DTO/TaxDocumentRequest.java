package com.tekkeyah.model.DTO;

/** Body of POST /api/donations/tax-documents. */
public record TaxDocumentRequest(Integer donorId, Integer year) {
}
