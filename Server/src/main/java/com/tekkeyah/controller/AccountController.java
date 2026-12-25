package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.AuthResponse;
import com.tekkeyah.model.DTO.ChangePasswordRequest;
import com.tekkeyah.model.DTO.ChannelRequest;
import com.tekkeyah.model.DTO.DeleteAccountRequest;
import com.tekkeyah.model.DTO.UpdateProfileRequest;
import com.tekkeyah.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ENDPOINTS for the account settings page. All need the login token, and
 * UserServiceProxy (PROXY) refuses another user's id with 403.
 *   GET    /api/account/{id}            the account
 *   PUT    /api/account/{id}/profile    name, email, phone + country code
 *   PUT    /api/account/{id}/channel    notification channel (STRATEGY)
 *   PUT    /api/account/{id}/password   needs the current password -> 204
 *   DELETE /api/account/{id}            needs the password         -> 204
 */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AuthService authService;

    public AccountController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/{id}")
    public AuthResponse one(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id) {
        return AuthResponse.from(authService.userServiceFor(token).getUser(id));
    }

    @PutMapping("/{id}/profile")
    public AuthResponse updateProfile(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody UpdateProfileRequest req) {
        return AuthResponse.from(authService.userServiceFor(token).updateProfile(id, req.fullName(), req.email(),
                req.countryCode(), req.phone()));
    }

    @PutMapping("/{id}/channel")
    public AuthResponse changeChannel(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody ChannelRequest req) {
        return AuthResponse.from(authService.userServiceFor(token).changeChannel(id, req.channel()));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody ChangePasswordRequest req) {
        authService.userServiceFor(token).changePassword(id, req.currentPassword(), req.newPassword());
        authService.logOutOtherSessions(token);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id, @RequestBody DeleteAccountRequest req) {
        authService.userServiceFor(token).deleteAccount(id, req.password());
        return ResponseEntity.noContent().build();
    }
}
