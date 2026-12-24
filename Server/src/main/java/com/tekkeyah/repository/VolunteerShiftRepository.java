package com.tekkeyah.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tekkeyah.model.entity.VolunteerShift;

public interface VolunteerShiftRepository extends JpaRepository<VolunteerShift, Integer> {

    java.util.List<VolunteerShift> findByTask(com.tekkeyah.model.entity.Task task);
}
