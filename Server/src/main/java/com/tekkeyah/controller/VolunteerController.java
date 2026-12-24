package com.tekkeyah.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tekkeyah.model.DTO.AvailabilityRequest;
import com.tekkeyah.model.DTO.LocationDto;
import com.tekkeyah.model.DTO.PreferencesRequest;
import com.tekkeyah.model.DTO.ShiftResponse;
import com.tekkeyah.model.DTO.SkillsRequest;
import com.tekkeyah.model.DTO.SkillsUpdateResponse;
import com.tekkeyah.model.DTO.TaskResponse;
import com.tekkeyah.model.DTO.VolunteerResponse;
import com.tekkeyah.pattern.strategy.VolunteerPool;
import com.tekkeyah.service.AuthService;
import com.tekkeyah.service.VolunteerService;

/**
 * ============================================================================
 * ENDPOINTS ({userId} is the user's id; make them a volunteer first with
 * POST /api/users/{userId}/volunteer)
 *   GET  /api/volunteers                              all volunteers + roles  (DECORATOR)
 *   GET  /api/volunteers/{userId}                     one volunteer + role    (DECORATOR)
 *   PUT  /api/volunteers/{userId}/skills              set skills, rebuild role(DECORATOR)
 *   PUT  /api/volunteers/{userId}/availability        {"available": true}
 *   PUT  /api/volunteers/{userId}/preferences         {"eventTypes": ["Workshop"]}
 *   PUT  /api/volunteers/{userId}/location            {"address","city","latitude","longitude"}
 *   GET  /api/volunteers/{userId}/opportunities?maxKm=50   open tasks they fit
 *   GET  /api/volunteers/{userId}/shifts              their shifts
 *
 * ACCESS (same rule as EventController / AccountController): the list is for
 * admins; everything under {userId} needs that user's login token, or an
 * admin's. No token -> 401, someone else's id -> 403.
 * ============================================================================
 */
@RestController
@RequestMapping("/api/volunteers")
public class VolunteerController {

    private static final String AUTH = "Authorization";

    private final VolunteerService service;
    private final AuthService authService;

    public VolunteerController(VolunteerService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    @GetMapping
    public List<VolunteerResponse> all(@RequestHeader(value = AUTH, required = false) String token) {
        authService.currentAdmin(token);
        return service.findAll();
    }

    @GetMapping("/{userId}")
    public VolunteerResponse one(@RequestHeader(value = AUTH, required = false) String token,
            @PathVariable int userId) {
        requireOwner(token, userId);
        return service.find(userId);
    }

    @PutMapping("/{userId}/skills")
    public SkillsUpdateResponse skills(@RequestHeader(value = AUTH, required = false) String token,
            @PathVariable int userId, @RequestBody SkillsRequest req) {
        requireOwner(token, userId);
        return service.updateSkills(userId, req.skills());
    }

    @PutMapping("/{userId}/availability")
    public VolunteerResponse availability(@RequestHeader(value = AUTH, required = false) String token,
            @PathVariable int userId, @RequestBody AvailabilityRequest req) {
        requireOwner(token, userId);
        return service.setAvailability(userId, req.available());
    }

    @PutMapping("/{userId}/preferences")
    public VolunteerResponse preferences(@RequestHeader(value = AUTH, required = false) String token,
            @PathVariable int userId, @RequestBody PreferencesRequest req) {
        requireOwner(token, userId);
        return service.updatePreferences(userId, req.eventTypes());
    }

    @PutMapping("/{userId}/location")
    public VolunteerResponse location(@RequestHeader(value = AUTH, required = false) String token,
            @PathVariable int userId, @RequestBody LocationDto req) {
        requireOwner(token, userId);
        return service.setLocation(userId, req);
    }

    @GetMapping("/{userId}/opportunities")
    public List<TaskResponse> opportunities(@PathVariable int userId,
                                            @RequestParam(required = false) Double maxKm) {
        return service.findOpportunities(userId, maxKm != null ? maxKm : VolunteerPool.DEFAULT_MAX_DISTANCE_KM);
    }

    @GetMapping("/{userId}/shifts")
    public List<ShiftResponse> shifts(@RequestHeader(value = AUTH, required = false) String token,
            @PathVariable int userId) {
        requireOwner(token, userId);
        return service.findShifts(userId);
    }

    /** 401 when not logged in, 403 for another user's id (an admin may use any). */
    private void requireOwner(String token, int userId) {
        authService.userServiceFor(token).findUser(userId);
    }
}
