package com.tekkeyah.repository;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonorProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface DonationRepository extends JpaRepository<Donation, Integer> {

    List<Donation> findByDonorOrderByDonatedAtDesc(DonorProfile donor);

    List<Donation> findByDonorAndDonatedAtBetweenOrderByDonatedAtAsc(
            DonorProfile donor, LocalDateTime from, LocalDateTime to);
}
