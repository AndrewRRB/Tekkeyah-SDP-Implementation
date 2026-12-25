package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.CancelEventRequest;
import com.tekkeyah.model.DTO.CreateEventRequest;
import com.tekkeyah.model.DTO.EventResponse;
import com.tekkeyah.model.DTO.MyEventResponse;
import com.tekkeyah.model.DTO.RegisterRequest;
import com.tekkeyah.model.DTO.RegistrationResponse;
import com.tekkeyah.pattern.facade.EventServiceFacade;
import com.tekkeyah.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Anyone may read the events. Registering needs the login token of that same user
 * (checked by UserServiceProxy); running an event needs an admin's token.
 */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private static final String AUTH = "Authorization";

    private final EventServiceFacade events;
    private final AuthService authService;

    public EventController(EventServiceFacade events, AuthService authService) {
        this.events = events;
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<EventResponse> schedule(@RequestHeader(value = AUTH, required = false) String token,
                                                  @RequestBody CreateEventRequest req) {
        authService.currentAdmin(token);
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
    public List<MyEventResponse> registeredBy(@RequestHeader(value = AUTH, required = false) String token,
                                              @PathVariable int userId) {
        requireOwner(token, userId);
        return events.getEventsOf(userId);
    }

    @GetMapping("/{id}")
    public EventResponse one(@PathVariable int id) {
        return events.getEvent(id);
    }

    @PutMapping("/{id}/start")
    public EventResponse start(@RequestHeader(value = AUTH, required = false) String token, @PathVariable int id) {
        authService.currentAdmin(token);
        return events.startEvent(authService.userServiceFor(token), id);
    }

    @PutMapping("/{id}/complete")
    public EventResponse complete(@RequestHeader(value = AUTH, required = false) String token, @PathVariable int id) {
        authService.currentAdmin(token);
        return events.completeEvent(authService.userServiceFor(token), id);
    }

    @PutMapping("/{id}/cancel")
    public EventResponse cancel(@RequestHeader(value = AUTH, required = false) String token, @PathVariable int id,
                                @RequestBody CancelEventRequest req) {
        authService.currentAdmin(token);
        return events.cancelEvent(authService.userServiceFor(token), id, req.reason());
    }

    @PostMapping("/{id}/registrations")
    public ResponseEntity<RegistrationResponse> register(@RequestHeader(value = AUTH, required = false) String token,
                                                         @PathVariable int id, @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED) // the proxy refuses another user's id
                .body(events.registerForEvent(authService.userServiceFor(token), id, req.userId(), req.paymentMethod(),
                        req.cardToken(), req.cardLastFour()));
    }

    /** The attendee list has names on it, so only admins see it. Users have /registered/{userId}. */
    @GetMapping("/{id}/registrations")
    public List<RegistrationResponse> registrations(@RequestHeader(value = AUTH, required = false) String token,
                                                    @PathVariable int id) {
        authService.currentAdmin(token);
        return events.getRegistrations(id);
    }

    @DeleteMapping("/{id}/registrations/{userId}")
    public ResponseEntity<Void> cancelRegistration(@RequestHeader(value = AUTH, required = false) String token,
                                                   @PathVariable int id, @PathVariable int userId) {
        requireOwner(token, userId);
        events.cancelRegistration(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/registrations/{userId}/attendance")
    public RegistrationResponse recordAttendance(@RequestHeader(value = AUTH, required = false) String token,
                                                 @PathVariable int id, @PathVariable int userId) {
        authService.currentAdmin(token);
        return events.recordAttendance(id, userId);
    }

    @PostMapping("/{id}/reminders")
    public ResponseEntity<Void> sendReminders(@RequestHeader(value = AUTH, required = false) String token,
                                              @PathVariable int id) {
        authService.currentAdmin(token);
        events.sendReminders(authService.userServiceFor(token), id);
        return ResponseEntity.noContent().build();
    }

    /** 401 when not logged in, 403 for another user's id (an admin may use any). */
    private void requireOwner(String token, int userId) {
        authService.userServiceFor(token).findUser(userId);
    }
}
