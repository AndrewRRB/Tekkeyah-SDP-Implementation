package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.ChannelRequest;
import com.tekkeyah.model.DTO.CreateUserRequest;
import com.tekkeyah.model.DTO.MessageRequest;
import com.tekkeyah.model.DTO.NeedRequest;
import com.tekkeyah.model.DTO.SkillsRequest;
import com.tekkeyah.model.DTO.UserResponse;
import com.tekkeyah.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * ============================================================================
 * ENDPOINTS AND THE PATTERN EACH ONE SHOWS
 *   POST   /api/users                      create user         (Strategy chosen)
 *   GET    /api/users                      list users
 *   GET    /api/users/{id}                 one user
 *   DELETE /api/users/{id}                 delete user + profiles (Composition)
 *   PUT    /api/users/{id}/channel         swap channel        (STRATEGY)
 *   POST   /api/users/{id}/notify          send a message      (OBSERVER -> Strategy)
 *   POST   /api/users/{id}/volunteer       add volunteer role  (COMPOSITION)
 *   POST   /api/users/{id}/donor           add donor role      (COMPOSITION)
 *   POST   /api/users/{id}/beneficiary     add beneficiary role(COMPOSITION)
 *   PUT    /api/users/{id}/volunteer/skills   set skills       (rebuilds the DECORATOR role; see also /api/volunteers)
 *   POST   /api/users/{id}/beneficiary/needs  add a need
 *
 * HOW IT CONNECTS
 *   Request DTOs in -> UserServiceProxy (PROXY: checks the login token's user)
 *   -> RealUserService -> UserResponse DTO out. Errors are turned
 *   into JSON by GlobalExceptionHandler. CORS for the React client is already
 *   configured in config/CorsConfig.
 * ============================================================================
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody CreateUserRequest req) {
        UserResponse created = authService.userServiceFor(token).createUser(
                req.name(), req.email(), req.countryCode(), req.phone(), req.channel());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<UserResponse> all(@RequestHeader(value = "Authorization", required = false) String token) {
        return authService.userServiceFor(token).getAllUsers();
    }

    @GetMapping("/{id}")
    public UserResponse one(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id) {
        return authService.userServiceFor(token).getUser(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id) {
        authService.userServiceFor(token).deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/channel")
    public UserResponse changeChannel(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody ChannelRequest req) {
        return authService.userServiceFor(token).changeChannel(id, req.channel());
    }

    @PostMapping("/{id}/notify")
    public ResponseEntity<Void> notifyUser(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody MessageRequest req) {
        authService.userServiceFor(token).notifyUser(id, req.message());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{id}/volunteer")
    public UserResponse becomeVolunteer(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id) {
        return authService.userServiceFor(token).becomeVolunteer(id);
    }

    @PostMapping("/{id}/donor")
    public UserResponse becomeDonor(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id) {
        return authService.userServiceFor(token).becomeDonor(id);
    }

    @PostMapping("/{id}/beneficiary")
    public UserResponse becomeBeneficiary(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id) {
        return authService.userServiceFor(token).becomeBeneficiary(id);
    }

    @PutMapping("/{id}/volunteer/skills")
    public UserResponse updateSkills(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody SkillsRequest req) {
        return authService.userServiceFor(token).updateSkills(id, req.skills());
    }

    @PostMapping("/{id}/beneficiary/needs")
    public UserResponse addNeed(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody NeedRequest req) {
        return authService.userServiceFor(token).addNeed(id, req.need());
    }
}
