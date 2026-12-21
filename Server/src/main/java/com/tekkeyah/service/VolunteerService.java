package com.tekkeyah.service;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.LocationDto;
import com.tekkeyah.model.DTO.ShiftResponse;
import com.tekkeyah.model.DTO.SkillsUpdateResponse;
import com.tekkeyah.model.DTO.TaskResponse;
import com.tekkeyah.model.DTO.VolunteerResponse;
import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;
import com.tekkeyah.model.enums.Skill;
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

    public VolunteerService(VolunteerProfileRepository volunteers, TaskRepository tasks) {
        this.volunteers = volunteers;
        this.tasks = tasks;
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
        return load(userId).getShifts().stream().map(ShiftResponse::from).toList();
    }

    VolunteerProfile load(int userId) {
        return volunteers.findByUser_UserID(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "user " + userId + " is not a volunteer (POST /api/users/" + userId + "/volunteer first)"));
    }
}
