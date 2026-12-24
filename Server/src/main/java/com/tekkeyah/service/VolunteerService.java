package com.tekkeyah.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.LocationDto;
import com.tekkeyah.model.DTO.ShiftResponse;
import com.tekkeyah.model.DTO.SkillsUpdateResponse;
import com.tekkeyah.model.DTO.TaskResponse;
import com.tekkeyah.model.DTO.VolunteerResponse;
import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;
import com.tekkeyah.model.entity.VolunteerShift;
import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.model.lookup.LookupType;
import com.tekkeyah.pattern.facade.EventServiceFacade;
import com.tekkeyah.repository.TaskRepository;
import com.tekkeyah.repository.VolunteerProfileRepository;

/**
 * ============================================================================
 * PATTERNS : DECORATOR (role rebuilt from skills), STRATEGY input data
 * PART     : Business logic for VolunteerProfile (VOLUNTEER MANAGEMENT box)
 * ----------------------------------------------------------------------------
 * Volunteers are looked up by their USER id, the same id the rest of the API
 * uses. A user becomes a volunteer through POST /api/users/{id}/volunteer.
 * ============================================================================
 */
@Service
@Transactional
public class VolunteerService {

    private final VolunteerProfileRepository volunteers;
    private final TaskRepository tasks;
    private final LookupTableService lookups;
    private final EventServiceFacade events;

    public VolunteerService(VolunteerProfileRepository volunteers, TaskRepository tasks,
                            LookupTableService lookups, EventServiceFacade events) {
        this.volunteers = volunteers;
        this.tasks = tasks;
        this.lookups = lookups;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<VolunteerResponse> findAll() {
        return volunteers.findAll().stream().map(VolunteerResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public VolunteerResponse find(int userId) {
        return VolunteerResponse.from(load(userId));
    }

    /** DECORATOR: new skills rebuild the role chain; unqualified open tasks are dropped. */
    public SkillsUpdateResponse updateSkills(int userId, Set<Skill> skills) {
        VolunteerProfile v = load(userId);
        if (skills != null) { // same rule as RealUserService.updateSkills (account page)
            skills.stream().filter(s -> s != null && !v.getSkills().contains(s))
                    .forEach(s -> lookups.requireAvailable(LookupType.SKILL, s.name()));
        }
        List<Task> dropped = v.updateSkills(skills);
        return new SkillsUpdateResponse(VolunteerResponse.from(v),
                dropped.stream().map(Task::getTaskID).toList());
    }

    public VolunteerResponse setAvailability(int userId, Boolean available) {
        if (available == null) {
            throw new IllegalArgumentException("available is required");
        }
        VolunteerProfile v = load(userId);
        v.setAvailability(available);
        return VolunteerResponse.from(v);
    }

    public VolunteerResponse updatePreferences(int userId, Set<String> eventTypes) {
        VolunteerProfile v = load(userId);
        if (eventTypes != null) { // event types the admin keeps active, e.g. "Workshop" (kind WORKSHOP)
            Set<String> active = lookups.findAll(LookupType.EVENT_TYPE.name(), false).stream()
                    .map(e -> e.getKind()).filter(k -> k != null)
                    .map(k -> k.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
            eventTypes.stream().filter(t -> t != null && !v.getPreferredEventTypes().contains(t)
                            && !active.contains(t.toLowerCase(Locale.ROOT)))
                    .findFirst().ifPresent(t -> {
                        throw new IllegalStateException("Event type \"" + t + "\" is not available right now");
                    });
        }
        v.updatePreferences(eventTypes);
        return VolunteerResponse.from(v);
    }

    public VolunteerResponse setLocation(int userId, LocationDto location) {
        if (location == null) {
            throw new IllegalArgumentException("location is required");
        }
        VolunteerProfile v = load(userId);
        v.setLocation(location.toLocation());
        return VolunteerResponse.from(v);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findOpportunities(int userId, double maxKm) {
        return load(userId).findOpportunities(tasks.findByCompletedFalse(), maxKm).stream()
                .map(TaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ShiftResponse> findShifts(int userId) {
        return load(userId).getShifts().stream().map(this::toShiftResponse).toList();
    }

    /** Adds the volunteer's own ticket payment, so a cancelled shift can show its refund. */
    ShiftResponse toShiftResponse(VolunteerShift s) {
        Event event = s.getTask().getEvent();
        return ShiftResponse.from(s, event == null ? null : ticketStatus(event, s.getVolunteer().getUser().getUserID()));
    }

    private PaymentStatus ticketStatus(Event event, int userId) {
        return events.getEventsOf(userId).stream()
                .filter(mine -> mine.event().id() == event.getEventID())
                .map(mine -> mine.registration().paymentStatus())
                .filter(Objects::nonNull).findFirst().orElse(null);
    }

    VolunteerProfile load(int userId) {
        return volunteers.findByUser_UserID(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "user " + userId + " is not a volunteer (POST /api/users/" + userId + "/volunteer first)"));
    }
}
