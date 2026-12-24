package com.tekkeyah.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tekkeyah.model.entity.ResourceDistribution;

public interface ResourceDistributionRepository extends JpaRepository<ResourceDistribution, Integer> {

    java.util.List<ResourceDistribution> findAllByOrderByDistributedAtAsc();

    java.util.List<ResourceDistribution> findByBeneficiaryOrderByDistributedAtAsc(com.tekkeyah.model.entity.BeneficiaryProfile beneficiary);
}
