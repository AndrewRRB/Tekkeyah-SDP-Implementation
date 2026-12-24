package com.tekkeyah.repository;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface DonationRepository extends JpaRepository<Donation, Integer> {

    List<Donation> findByDonorOrderByDonatedAtDesc(DonorProfile donor);

    List<Donation> findByDonorAndDonatedAtBetweenOrderByDonatedAtAsc(
            DonorProfile donor, LocalDateTime from, LocalDateTime to);

    @Query("select coalesce(sum(d.amount), 0) from MonetaryDonation d")
    double totalMoney();

    @Query("select coalesce(sum(d.mealWeight), 0) from MealDonation d")
    double totalFoodKg();

    @Query("select count(v) from VolunteerProfile v")
    long countVolunteers();
}
