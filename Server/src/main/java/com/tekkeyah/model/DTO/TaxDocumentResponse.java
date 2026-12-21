package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.TaxDocument;

import java.time.LocalDateTime;

/** A generated tax document: totals plus the rendered text (TaxDocument.generate()). */
public record TaxDocumentResponse(int documentId,
                                  int year,
                                  int receiptCount,
                                  double totalDeductible,
                                  LocalDateTime issuedAt,
                                  String document) {

    public static TaxDocumentResponse from(TaxDocument t) {
        return new TaxDocumentResponse(t.getDocumentID(), t.getTaxYear(), t.getReceipts().size(),
                t.getTotalDeductible(), t.getIssuedAt(), t.generate());
    }
}
