package com.tekkeyah.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.tekkeyah.model.DTO.CreateProgramRequest;
import com.tekkeyah.model.DTO.DistributionRequest;
import com.tekkeyah.model.DTO.DistributionResponse;
import com.tekkeyah.model.DTO.ProgramResponse;
import com.tekkeyah.service.AuthService;
import com.tekkeyah.service.ProgramService;

/**
 * ============================================================================
 * ENDPOINTS
 *   POST /api/programs                                   {"name": "Food parcels"}
 *   GET  /api/programs
 *   POST /api/programs/{id}/beneficiaries/{userId}       enroll a beneficiary
 *   POST /api/programs/{id}/distributions                {"beneficiaryUserId","resource","quantity"}
 *   GET  /api/distributions                              DistributionLog, by date
 *   GET  /api/distributions/beneficiary/{userId}         one beneficiary, by date
 *
 * ACCESS: admins only, except a beneficiary may read their own history.
 * ============================================================================
 */
@RestController
public class ProgramController {

    private static final String AUTH = "Authorization";

    private final ProgramService service;
    private final AuthService authService;

    public ProgramController(ProgramService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    @PostMapping("/api/programs")
    public ResponseEntity<ProgramResponse> create(@RequestHeader(value = AUTH, required = false) String token,
                                                  @RequestBody CreateProgramRequest req) {
        authService.currentAdmin(token);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req.name()));
    }

    @GetMapping("/api/programs")
    public List<ProgramResponse> all(@RequestHeader(value = AUTH, required = false) String token) {
        authService.currentAdmin(token);
        return service.findAll();
    }

    @PostMapping("/api/programs/{id}/beneficiaries/{userId}")
    public ProgramResponse enroll(@RequestHeader(value = AUTH, required = false) String token,
                                  @PathVariable int id, @PathVariable int userId) {
        authService.currentAdmin(token);
        return service.enroll(id, userId);
    }

    @PostMapping("/api/programs/{id}/distributions")
    public ResponseEntity<DistributionResponse> distribute(@RequestHeader(value = AUTH, required = false) String token,
                                                           @PathVariable int id,
                                                           @RequestBody DistributionRequest req) {
        authService.currentAdmin(token);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.distribute(id, req));
    }

    @GetMapping("/api/distributions")
    public List<DistributionResponse> log(@RequestHeader(value = AUTH, required = false) String token) {
        authService.currentAdmin(token);
        return service.allByDate();
    }

    @GetMapping("/api/distributions/beneficiary/{userId}")
    public List<DistributionResponse> forBeneficiary(@RequestHeader(value = AUTH, required = false) String token,
                                                     @PathVariable int userId) {
        authService.userServiceFor(token).findUser(userId); // the beneficiary themself, or an admin
        return service.forBeneficiary(userId);
    }
}
