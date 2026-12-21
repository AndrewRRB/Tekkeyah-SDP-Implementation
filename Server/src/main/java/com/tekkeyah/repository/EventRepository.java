package com.tekkeyah.repository;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Integer> {

    /** One user's registrations, earliest event first. */
    @Query("select r from EventRegistration r where r.attendee.userID = :userId order by r.event.startDateTime")
    List<EventRegistration> findRegistrationsOf(int userId);
}