package com.tekkeyah.model.lookup;

import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.pattern.factory.DonationCreator;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lookup table: donation types. The kind decides the FACTORY METHOD creator, through the existing enum. */
@Entity
@Table(name = "donation_types")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class DonationType extends LookupEntry {

    private String kind;
    private boolean requiresPayment;
    private String receiptTemplate;

    protected DonationType() {}

    public DonationType(String name, String description, String kind, boolean requiresPayment, String receiptTemplate) {
        super(name, description);
        this.kind = kind;
        this.requiresPayment = requiresPayment;
        this.receiptTemplate = receiptTemplate;
    }

    public DonationCreator getCreator(DonationRequest req, DonationPayment payment) {
        return com.tekkeyah.model.enums.DonationType.valueOf(kind).getCreator(req, payment);
    }

    @Override
    public LookupType getType() { return LookupType.DONATION_TYPE; }

    @Override
    public String getKind() { return kind; }

    @Override
    public Map<String, Object> getDetails() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("kind", kind);
        details.put("requiresPayment", requiresPayment);
        details.put("receiptTemplate", receiptTemplate);
        return details;
    }

    public boolean isRequiresPayment() { return requiresPayment; }

    public String getReceiptTemplate() { return receiptTemplate; }
}
