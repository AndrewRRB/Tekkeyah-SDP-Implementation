package com.tekkeyah.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tekkeyah.model.entity.VolunteerProfile;

public interface VolunteerProfileRepository extends JpaRepository<VolunteerProfile, Integer> {

    java.util.Optional<VolunteerProfile> findByUser_UserID(int userId);
}
