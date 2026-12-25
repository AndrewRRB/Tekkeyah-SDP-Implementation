package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.AuthResponse;
import com.tekkeyah.model.DTO.ForgotPasswordRequest;
import com.tekkeyah.model.DTO.LoginRequest;
import com.tekkeyah.model.DTO.ResetPasswordRequest;
import com.tekkeyah.model.DTO.SignUpRequest;
import com.tekkeyah.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ENDPOINTS
 *   POST /api/auth/signup   create an account (+ role profile)   -> 201
 *   POST /api/auth/login    check email + password              -> 200 / 401
 *   POST /api/auth/forgot-password  send a reset code           -> 204, even for an unknown email
 *   POST /api/auth/reset-password   code + new password         -> 204 / 400
 *   POST /api/auth/logout   ends this login token               -> 204
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signUp(@RequestBody SignUpRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signUp(req));
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@RequestBody ForgotPasswordRequest req) {
        authService.forgotPassword(req);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String token) {
        authService.logout(token);
        return ResponseEntity.noContent().build();
    }
}
