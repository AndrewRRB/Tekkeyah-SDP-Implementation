package com.tekkeyah.model.entity;

import com.tekkeyah.pattern.template.DocumentGenerator;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * PATTERN : TEMPLATE METHOD (ConcreteClass of DocumentGenerator).
 * A donor's yearly summary of their receipts (1..*). Overrides renderHeader()
 * (donor + tax year) and renderBody() (table of receipts).
 * receipts is many-to-many so a second document for the same year can reuse them.
 */
@Entity
@Table(name = "tax_documents")
public class TaxDocument extends DocumentGenerator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int documentID;

    // UML: - donor: DonorProfile
    @ManyToOne(optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private DonorProfile donor;

    private int taxYear;

    @ManyToMany
    @JoinTable(
        name = "tax_document_receipts",
        joinColumns = @JoinColumn(name = "document_id"),
        inverseJoinColumns = @JoinColumn(name = "receipt_id")
    )
    private List<Receipt> receipts = new ArrayList<>();

    private double totalDeductible;

    protected TaxDocument() {
        super();
    }

    public TaxDocument(DonorProfile donor, int taxYear, List<Receipt> receipts) {
        super("Annual Tax Statement");
        if (donor == null) {
            throw new IllegalArgumentException("donor is required");
        }
        if (receipts == null || receipts.isEmpty()) {
            throw new IllegalArgumentException("no donations in " + taxYear);
        }
        this.donor = donor;
        this.taxYear = taxYear;
        this.receipts = new ArrayList<>(receipts);
        this.totalDeductible = receipts.stream().mapToDouble(r -> r.getDonation().getAmount()).sum();
    }

    @Override
    protected void renderHeader(StringBuilder out) {
        super.renderHeader(out);
        out.append("Donor:    ").append(donor.getUser().getName()).append('\n')
           .append("Tax year: ").append(taxYear).append('\n')
           .append("----------------------------------------\n");
    }

    @Override
    protected void renderBody(StringBuilder out) {
        out.append(String.format("%-12s %-10s %12s%n", "Receipt", "Type", "Value"));
        for (Receipt r : receipts) {
            Donation d = r.getDonation();
            out.append(String.format("%-12s %-10s %12.2f%n",
                    r.getReceiptNumber(), d.getClass().getSimpleName().replace("Donation", ""), d.getAmount()));
        }
        out.append(String.format("%-23s %12.2f%n", "Total deductible", totalDeductible));
    }

    public int getDocumentID() { return documentID; }

    public DonorProfile getDonor() { return donor; }

    public int getTaxYear() { return taxYear; }

    public List<Receipt> getReceipts() { return Collections.unmodifiableList(receipts); }

    public double getTotalDeductible() { return totalDeductible; }
}
