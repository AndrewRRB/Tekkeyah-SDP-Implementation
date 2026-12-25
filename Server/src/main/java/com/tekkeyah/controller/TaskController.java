package com.tekkeyah.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tekkeyah.model.DTO.CreateTaskRequest;
import com.tekkeyah.model.DTO.MatchResponse;
import com.tekkeyah.model.DTO.ShiftResponse;
import com.tekkeyah.model.DTO.TaskSignUpRequest;
import com.tekkeyah.model.DTO.TaskResponse;
import com.tekkeyah.service.AuthService;
import com.tekkeyah.service.TaskService;

/**
 * ============================================================================
 * ENDPOINTS AND THE PATTERN EACH ONE SHOWS
 *   POST   /api/tasks                               create a task
 *   GET    /api/tasks?open=true                     list tasks
 *   GET    /api/tasks/{id}                          one task
 *   GET    /api/tasks/{id}/eligible?order=preferred|nearest&maxKm=50
 *                                                   ranked volunteers (STRATEGY)
 *   POST   /api/tasks/{id}/notify?order=...         notify them in that order
 *                                                   (STRATEGY -> User.notify)
 *   POST   /api/tasks/{id}/signups                  {"volunteerUserId", "start", "end"}
 *   DELETE /api/tasks/{id}/signups/{userId}         leave the task
 *   POST   /api/tasks/{id}/complete                 complete + log hours
 *
 * ACCESS: creating, ranking, notifying and completing are for admins.
 * Listing needs a login. Signing up / leaving needs that volunteer's own
 * login (or an admin's). No token -> 401, not allowed -> 403.
 * ============================================================================
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private static final String AUTH = "Authorization";

    private final TaskService service;
    private final AuthService authService;

    public TaskController(TaskService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> create(@RequestHeader(value = AUTH, required = false) String token,
                                               @RequestBody CreateTaskRequest req) {
        authService.currentAdmin(token);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    @GetMapping
    public List<TaskResponse> all(@RequestHeader(value = AUTH, required = false) String token,
                                  @RequestParam(defaultValue = "false") boolean open) {
        requireLogin(token);
        return service.findAll(open);
    }

    @GetMapping("/{id}")
    public TaskResponse one(@RequestHeader(value = AUTH, required = false) String token, @PathVariable int id) {
        requireLogin(token);
        return service.find(id);
    }

    @GetMapping("/{id}/eligible")
    public List<MatchResponse> eligible(@RequestHeader(value = AUTH, required = false) String token,
                                        @PathVariable int id,
                                        @RequestParam(required = false) String order,
                                        @RequestParam(required = false) Double maxKm) {
        authService.currentAdmin(token);
        return service.eligible(id, order, maxKm);
    }

    @PostMapping("/{id}/notify")
    public List<MatchResponse> notifyVolunteers(@RequestHeader(value = AUTH, required = false) String token,
                                                @PathVariable int id,
                                                @RequestParam(required = false) String order,
                                                @RequestParam(required = false) Double maxKm) {
        authService.currentAdmin(token);
        return service.notifyVolunteers(authService.userServiceFor(token), id, order, maxKm);
    }

    @PostMapping("/{id}/signups")
    public ResponseEntity<ShiftResponse> signUp(@RequestHeader(value = AUTH, required = false) String token,
                                                @PathVariable int id, @RequestBody TaskSignUpRequest req) {
        if (req == null || req.volunteerUserId() == null) {
            throw new IllegalArgumentException("volunteerUserId is required");
        }
        requireOwner(token, req.volunteerUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.signUp(id, req));
    }

    @DeleteMapping("/{id}/signups/{userId}")
    public TaskResponse leave(@RequestHeader(value = AUTH, required = false) String token, @PathVariable int id, @PathVariable int userId) {
        requireOwner(token, userId);
        return service.unassign(id, userId);
    }

    @PostMapping("/{id}/complete")
    public TaskResponse complete(@RequestHeader(value = AUTH, required = false) String token, @PathVariable int id) {
        authService.currentAdmin(token);
        return service.complete(id);
    }

    /** 401 when not logged in. */
    private void requireLogin(String token) {
        authService.userServiceFor(token);
    }

    /** 401 when not logged in, 403 for another user's id (an admin may use any). */
    private void requireOwner(String token, int userId) {
        authService.userServiceFor(token).findUser(userId);
    }
}
