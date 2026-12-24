package com.tekkeyah.service;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tekkeyah.model.entity.BeneficiaryProfile;
import com.tekkeyah.model.entity.ResourceDistribution;
import com.tekkeyah.repository.ResourceDistributionRepository;

/**
 * ============================================================================
 * PATTERN : none (log over the distributions table)
 * PART    : DistributionLog, in the DISTRIBUTION LOG box of the diagram
 * ----------------------------------------------------------------------------
 * The single place distributions are recorded and read back. Both getters
 * return the list sorted by distributedAt. ImpactReport and the beneficiary
 * dashboard read it (FR-BEN-02/04/05).
 *
 * The diagram's "distributions: List" is the resource_distributions table,
 * reached through ResourceDistributionRepository.
 * ============================================================================
 */
@Component
@Transactional
public class DistributionLog {

    private final ResourceDistributionRepository distributions;

    public DistributionLog(ResourceDistributionRepository distributions) {
        this.distributions = distributions;
    }

    public ResourceDistribution record(ResourceDistribution d) {
        d.record();
        return distributions.save(d);
    }

    @Transactional(readOnly = true)
    public List<ResourceDistribution> getAllByDate() {
        return distributions.findAllByOrderByDistributedAtAsc();
    }

    @Transactional(readOnly = true)
    public List<ResourceDistribution> forBeneficiary(BeneficiaryProfile b) {
        return distributions.findByBeneficiaryOrderByDistributedAtAsc(b);
    }
}
