package com.tekkeyah.repository;

import com.tekkeyah.model.entity.DonationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DonationTypeRepository extends JpaRepository<DonationType, Integer> {

    Optional<DonationType> findByKind(String kind);

    boolean existsByKind(String kind);
}
