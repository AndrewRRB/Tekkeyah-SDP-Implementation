package com.tekkeyah.repository;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Integer> {

    /** Events happening now, plus scheduled ones that are not over: people can join until an admin starts the event. */
    @Query("select e from Event e where e.status = ONGOING or (e.status = SCHEDULED and (e.startDateTime > :now or e.endDateTime > :now)) order by e.startDateTime")
    List<Event> findUpcoming(LocalDateTime now);

    /** One user's registrations, earliest event first. */
    @Query("select r from EventRegistration r where r.attendee.userID = :userId order by r.event.startDateTime")
    List<EventRegistration> findRegistrationsOf(int userId);
}