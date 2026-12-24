package com.tekkeyah.model.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

/**
 * ============================================================================
 * PATTERN : none (domain class)
 * PART    : Program, in the BENEFICIARY SERVICES box of the diagram
 * ----------------------------------------------------------------------------
 * A service the organisation runs (food parcels, school kits...). Beneficiaries
 * are enrolled in it and it delivers ResourceDistributions to them, which the
 * DistributionLog records.
 *
 * DIFFERS FROM THE DIAGRAM
 *   evaluate(): ImpactReport is left out until the Reports classes exist
 *   (Donations owns Report / ImpactReport). distribute(...) is added to make
 *   the "Program delivers ResourceDistribution" link concrete.
 * ============================================================================
 */
@Entity
@Table(name = "programs")
public class Program {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "program_id")
    private int programID;

    @Column(name = "name", nullable = false)
    private String name;

    @ManyToMany
    @JoinTable(name = "program_beneficiaries",
            joinColumns = @JoinColumn(name = "program_id"),
            inverseJoinColumns = @JoinColumn(name = "beneficiary_id"))
    private List<BeneficiaryProfile> beneficiaries = new ArrayList<>();

    protected Program() {}

    public Program(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("program name must not be blank");
        }
        this.name = name.trim();
    }

    public void enroll(BeneficiaryProfile b) {
        Objects.requireNonNull(b, "beneficiary must not be null");
        if (!beneficiaries.contains(b)) {
            beneficiaries.add(b);
        }
    }

    public boolean isEnrolled(BeneficiaryProfile b) {
        return beneficiaries.contains(b);
    }

    /** Creates a distribution of this program to an enrolled beneficiary. */
    public ResourceDistribution distribute(BeneficiaryProfile b, String resource, double quantity,
                                           LocalDateTime at) {
        if (!isEnrolled(b)) {
            throw new IllegalArgumentException("beneficiary is not enrolled in " + name);
        }
        return new ResourceDistribution(b, this, resource, quantity, at);
    }

    public int getProgramID() { return programID; }

    public String getName() { return name; }

    public List<BeneficiaryProfile> getBeneficiaries() { return Collections.unmodifiableList(beneficiaries); }
}
