package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.CancelEventRequest;
import com.tekkeyah.model.DTO.CreateEventRequest;
import com.tekkeyah.model.DTO.EventResponse;
import com.tekkeyah.model.DTO.MyEventResponse;
import com.tekkeyah.model.DTO.RegisterRequest;
import com.tekkeyah.model.DTO.RegistrationResponse;
import com.tekkeyah.pattern.facade.EventServiceFacade;
import com.tekkeyah.service.RealUserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    /** Who is calling. Sent by the client; replace with a login token when one exists. */
    private static final String USER_ID = "X-User-Id";

    private final EventServiceFacade events;
    private final RealUserService users; // only for the admin check

    public EventController(EventServiceFacade events, RealUserService users) {
        this.events = events;
        this.users = users;
    }

    @PostMapping
    public ResponseEntity<EventResponse> schedule(@RequestBody CreateEventRequest req,
                                                  @RequestHeader(value = USER_ID, required = false) Integer callerId) {
        users.requireAdmin(callerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(events.createEvent(req));
    }

    @GetMapping
    public List<EventResponse> all() {
        return events.getAllEvents();
    }

    @GetMapping("/upcoming")
    public List<EventResponse> upcoming() {
        return events.getUpcomingEvents();
    }

    @GetMapping("/registered/{userId}")
    public List<MyEventResponse> registeredBy(@PathVariable int userId) {
        return events.getEventsOf(userId);
    }

    @GetMapping("/{id}")
    public EventResponse one(@PathVariable int id) {
        return events.getEvent(id);
    }

    @PutMapping("/{id}/start")
    public EventResponse start(@PathVariable int id,
                               @RequestHeader(value = USER_ID, required = false) Integer callerId) {
        users.requireAdmin(callerId);
        return events.startEvent(id);
    }

    @PutMapping("/{id}/complete")
    public EventResponse complete(@PathVariable int id,
                                  @RequestHeader(value = USER_ID, required = false) Integer callerId) {
        users.requireAdmin(callerId);
        return events.completeEvent(id);
    }

    @PutMapping("/{id}/cancel")
    public EventResponse cancel(@PathVariable int id, @RequestBody CancelEventRequest req,
                                @RequestHeader(value = USER_ID, required = false) Integer callerId) {
        users.requireAdmin(callerId);
        return events.cancelEvent(id, req.reason());
    }

    @PostMapping("/{id}/registrations")
    public ResponseEntity<RegistrationResponse> register(@PathVariable int id,
                                                         @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(events.registerForEvent(id, req.userId(), req.paymentMethod(),
                        req.cardToken(), req.cardLastFour()));
    }

    @GetMapping("/{id}/registrations")
    public List<RegistrationResponse> registrations(@PathVariable int id) {
        return events.getRegistrations(id);
    }

    @DeleteMapping("/{id}/registrations/{userId}")
    public ResponseEntity<Void> cancelRegistration(@PathVariable int id, @PathVariable int userId) {
        events.cancelRegistration(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/registrations/{userId}/attendance")
    public RegistrationResponse recordAttendance(@PathVariable int id, @PathVariable int userId,
                                                 @RequestHeader(value = USER_ID, required = false) Integer callerId) {
        users.requireAdmin(callerId);
        return events.recordAttendance(id, userId);
    }

    @PostMapping("/{id}/reminders")
    public ResponseEntity<Void> sendReminders(@PathVariable int id,
                                              @RequestHeader(value = USER_ID, required = false) Integer callerId) {
        users.requireAdmin(callerId);
        events.sendReminders(id);
        return ResponseEntity.noContent().build();
    }
}