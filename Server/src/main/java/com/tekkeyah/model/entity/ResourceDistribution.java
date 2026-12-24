package com.tekkeyah.model.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * ============================================================================
 * PATTERN : none (domain class)
 * PART    : ResourceDistribution, in the BENEFICIARY SERVICES box
 * ----------------------------------------------------------------------------
 * One hand-over of a resource (e.g. 3 food parcels) from a Program to a
 * beneficiary. Created by Program.distribute(...), checked by record(), and
 * kept in date order by the DistributionLog.
 * ============================================================================
 */
@Entity
@Table(name = "resource_distributions")
public class ResourceDistribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "distribution_id")
    private int distributionID;

    @ManyToOne(optional = false)
    @JoinColumn(name = "beneficiary_id", nullable = false)
    private BeneficiaryProfile beneficiary;

    @ManyToOne(optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(name = "resource", nullable = false)
    private String resource;

    @Column(name = "quantity", nullable = false)
    private double quantity;

    @Column(name = "distributed_at", nullable = false)
    private LocalDateTime distributedAt;

    protected ResourceDistribution() {}

    ResourceDistribution(BeneficiaryProfile beneficiary, Program program, String resource,
                         double quantity, LocalDateTime distributedAt) {
        this.beneficiary = beneficiary;
        this.program = program;
        this.resource = resource;
        this.quantity = quantity;
        this.distributedAt = distributedAt;
    }

    /** Validates the distribution and stamps the time if none was given. */
    public void record() {
        Objects.requireNonNull(beneficiary, "beneficiary is required");
        Objects.requireNonNull(program, "program is required");
        if (resource == null || resource.isBlank()) {
            throw new IllegalArgumentException("resource must not be blank");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        resource = resource.trim();
        if (distributedAt == null) {
            distributedAt = LocalDateTime.now();
        }
    }

    public int getDistributionID() { return distributionID; }

    public BeneficiaryProfile getBeneficiary() { return beneficiary; }

    public Program getProgram() { return program; }

    public String getResource() { return resource; }

    public double getQuantity() { return quantity; }

    public LocalDateTime getDistributedAt() { return distributedAt; }
}
