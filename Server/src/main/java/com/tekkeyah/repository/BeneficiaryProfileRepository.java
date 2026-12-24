package com.tekkeyah.repository;

import com.tekkeyah.model.entity.BeneficiaryProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BeneficiaryProfileRepository extends JpaRepository<BeneficiaryProfile, Integer> {

    List<BeneficiaryProfile> findAllByUser_DeletedFalseOrderByVerifiedAscUser_NameAsc();
}
