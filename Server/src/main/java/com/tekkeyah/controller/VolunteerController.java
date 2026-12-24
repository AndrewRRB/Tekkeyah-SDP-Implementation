package com.tekkeyah.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
 * ============================================================================
 */
@RestController
@RequestMapping("/api/volunteers")
public class VolunteerController {

    private final VolunteerService service;

    public VolunteerController(VolunteerService service) {
        this.service = service;
    }

    @GetMapping
    public List<VolunteerResponse> all() {
        return service.findAll();
    }

    @GetMapping("/{userId}")
    public VolunteerResponse one(@PathVariable int userId) {
        return service.find(userId);
    }

    @PutMapping("/{userId}/skills")
    public SkillsUpdateResponse skills(@PathVariable int userId, @RequestBody SkillsRequest req) {
        return service.updateSkills(userId, req.skills());
    }

    @PutMapping("/{userId}/availability")
    public VolunteerResponse availability(@PathVariable int userId, @RequestBody AvailabilityRequest req) {
        return service.setAvailability(userId, req.available());
    }

    @PutMapping("/{userId}/preferences")
    public VolunteerResponse preferences(@PathVariable int userId, @RequestBody PreferencesRequest req) {
        return service.updatePreferences(userId, req.eventTypes());
    }

    @PutMapping("/{userId}/location")
    public VolunteerResponse location(@PathVariable int userId, @RequestBody LocationDto req) {
        return service.setLocation(userId, req);
    }

    @GetMapping("/{userId}/opportunities")
    public List<TaskResponse> opportunities(@PathVariable int userId,
                                            @RequestParam(required = false) Double maxKm) {
        return service.findOpportunities(userId, maxKm != null ? maxKm : VolunteerPool.DEFAULT_MAX_DISTANCE_KM);
    }

    @GetMapping("/{userId}/shifts")
    public List<ShiftResponse> shifts(@PathVariable int userId) {
        return service.findShifts(userId);
    }
}
