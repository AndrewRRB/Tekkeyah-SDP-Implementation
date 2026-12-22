package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.TaxDocument;

import java.time.LocalDateTime;

/** Result of POST /api/donations/tax-documents: the totals plus the rendered document. */
public record TaxDocumentResponse(
        int documentId,
        int year,
        int receiptCount,
        double totalDeductible,
        LocalDateTime issuedAt,
        String document) {

    public static TaxDocumentResponse from(TaxDocument t) {
        return new TaxDocumentResponse(
                t.getDocumentID(),
                t.getTaxYear(),
                t.getReceipts().size(),
                t.getTotalDeductible(),
                t.getIssuedAt(),
                t.generate());
    }
}
