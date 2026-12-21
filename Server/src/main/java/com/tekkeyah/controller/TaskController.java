package com.tekkeyah.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tekkeyah.model.DTO.CreateTaskRequest;
import com.tekkeyah.model.DTO.MatchResponse;
import com.tekkeyah.model.DTO.ShiftResponse;
import com.tekkeyah.model.DTO.SignUpRequest;
import com.tekkeyah.model.DTO.TaskResponse;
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
 * ============================================================================
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> create(@RequestBody CreateTaskRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    @GetMapping
    public List<TaskResponse> all(@RequestParam(defaultValue = "false") boolean open) {
        return service.findAll(open);
    }

    @GetMapping("/{id}")
    public TaskResponse one(@PathVariable int id) {
        return service.find(id);
    }

    @GetMapping("/{id}/eligible")
    public List<MatchResponse> eligible(@PathVariable int id,
                                        @RequestParam(required = false) String order,
                                        @RequestParam(required = false) Double maxKm) {
        return service.eligible(id, order, maxKm);
    }

    @PostMapping("/{id}/notify")
    public List<MatchResponse> notifyVolunteers(@PathVariable int id,
                                                @RequestParam(required = false) String order,
                                                @RequestParam(required = false) Double maxKm) {
        return service.notifyVolunteers(id, order, maxKm);
    }

    @PostMapping("/{id}/signups")
    public ResponseEntity<ShiftResponse> signUp(@PathVariable int id, @RequestBody SignUpRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.signUp(id, req));
    }

    @DeleteMapping("/{id}/signups/{userId}")
    public TaskResponse leave(@PathVariable int id, @PathVariable int userId) {
        return service.unassign(id, userId);
    }

    @PostMapping("/{id}/complete")
    public TaskResponse complete(@PathVariable int id) {
        return service.complete(id);
    }
}
