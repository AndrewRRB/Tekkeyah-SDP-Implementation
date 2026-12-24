package com.tekkeyah.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.CreateTaskRequest;
import com.tekkeyah.model.DTO.MatchResponse;
import com.tekkeyah.model.DTO.ShiftResponse;
import com.tekkeyah.model.DTO.TaskSignUpRequest;
import com.tekkeyah.model.DTO.TaskResponse;
import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;
import com.tekkeyah.model.entity.VolunteerShift;
import com.tekkeyah.pattern.strategy.NearestFirstMatching;
import com.tekkeyah.pattern.strategy.PreferredFirstMatching;
import com.tekkeyah.pattern.strategy.VolunteerMatchingStrategy;
import com.tekkeyah.pattern.strategy.VolunteerPool;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.TaskRepository;
import com.tekkeyah.repository.VolunteerProfileRepository;
import com.tekkeyah.repository.VolunteerShiftRepository;

/**
 * ============================================================================
 * PATTERN : STRATEGY (picks the matching strategy and builds the CONTEXT)
 * PART    : Business logic for Task, VolunteerShift and VolunteerPool
 * ----------------------------------------------------------------------------
 * eligible(taskId, order, maxKm) is the "done when" of the volunteer part:
 * a task lists its eligible volunteers in order. order picks the strategy:
 *   "preferred" (default) -> PreferredFirstMatching
 *   "nearest"             -> NearestFirstMatching
 * Adding a strategy = one new class + one line in strategyFor().
 * ============================================================================
 */
@Service
@Transactional
public class TaskService {

    private final TaskRepository tasks;
    private final EventRepository events;
    private final VolunteerProfileRepository volunteers;
    private final VolunteerShiftRepository shifts;
    private final VolunteerService volunteerService;
    private final UserService userService;

    public TaskService(TaskRepository tasks, EventRepository events, VolunteerProfileRepository volunteers,
                       VolunteerShiftRepository shifts, VolunteerService volunteerService,
                       UserService userService) {
        this.tasks = tasks;
        this.events = events;
        this.volunteers = volunteers;
        this.shifts = shifts;
        this.volunteerService = volunteerService;
        this.userService = userService;
    }

    public TaskResponse create(CreateTaskRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("request body is required");
        }
        Event event = null;
        if (req.eventId() != null) {
            event = events.findById(req.eventId())
                    .orElseThrow(() -> new ResourceNotFoundException("event " + req.eventId() + " not found"));
        }
        if (req.requiredSkills() != null && req.requiredSkills().stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("requiredSkills must not contain null");
        }
        Task t = new Task(req.title(), event, req.requiredSkills(),
                req.location() != null ? req.location().toLocation() : null,
                req.slots() != null ? req.slots() : 1);
        return TaskResponse.from(tasks.save(t));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findAll(boolean openOnly) {
        List<Task> list = openOnly ? tasks.findByCompletedFalse() : tasks.findAll();
        return list.stream().map(TaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse find(int id) {
        return TaskResponse.from(load(id));
    }

    /** STRATEGY: eligible volunteers for the task, best match first. */
    @Transactional(readOnly = true)
    public List<MatchResponse> eligible(int id, String order, Double maxKm) {
        Task t = load(id);
        return toMatches(poolFor(order, maxKm).availableFor(t), t);
    }

    /** Notifies the ranked volunteers through each user's NotificationStrategy. */
    public List<MatchResponse> notifyVolunteers(int id, String order, Double maxKm) {
        Task t = load(id);
        VolunteerPool pool = poolFor(order, maxKm);
        pool.getVolunteers().forEach(v -> userService.findUser(v.getUser().getUserID()));
        return toMatches(t.notifyAvailableVolunteers(pool), t);
    }

    public ShiftResponse signUp(int id, TaskSignUpRequest req) {
        if (req == null || req.volunteerUserId() == null) {
            throw new IllegalArgumentException("volunteerUserId is required");
        }
        Task t = load(id);
        VolunteerProfile v = volunteerService.load(req.volunteerUserId());
        VolunteerShift shift = (req.start() == null && req.end() == null)
                ? v.signUp(t)
                : v.signUp(t, req.start(), req.end());
        return volunteerService.toShiftResponse(shifts.save(shift));
    }

    public TaskResponse unassign(int id, int volunteerUserId) {
        Task t = load(id);
        VolunteerProfile v = volunteerService.load(volunteerUserId);
        if (t.isCompleted()) {
            throw new IllegalStateException("task is already completed");
        }
        v.leave(t);
        return TaskResponse.from(t);
    }

    /** Completes the task and adds every shift's hours to its volunteer's total. */
    public TaskResponse complete(int id) {
        Task t = load(id);
        t.complete();
        for (VolunteerShift s : shifts.findByTask(t)) {
            s.getVolunteer().logHours(s);
        }
        return TaskResponse.from(t);
    }

    // ------------------------------ helpers --------------------------------

    private VolunteerPool poolFor(String order, Double maxKm) {
        return new VolunteerPool(volunteers.findAll(), strategyFor(order),
                maxKm != null ? maxKm : VolunteerPool.DEFAULT_MAX_DISTANCE_KM);
    }

    /** The single place that maps an order name to its matching strategy. */
    static VolunteerMatchingStrategy strategyFor(String order) {
        String key = order == null ? "preferred" : order.trim().toLowerCase(Locale.ROOT);
        return switch (key) {
            case "preferred", "preferred-first", "preferred_first" -> new PreferredFirstMatching();
            case "nearest", "nearest-first", "nearest_first" -> new NearestFirstMatching();
            default -> throw new IllegalArgumentException(
                    "unknown order '" + order + "', use 'preferred' or 'nearest'");
        };
    }

    private static List<MatchResponse> toMatches(List<VolunteerProfile> ranked, Task t) {
        List<MatchResponse> out = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            out.add(MatchResponse.from(i + 1, ranked.get(i), t));
        }
        return out;
    }

    private Task load(int id) {
        return tasks.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("task " + id + " not found"));
    }
}
