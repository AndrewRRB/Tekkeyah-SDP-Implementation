package com.tekkeyah.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.tekkeyah.model.DTO.CreateProgramRequest;
import com.tekkeyah.model.DTO.DistributionRequest;
import com.tekkeyah.model.DTO.DistributionResponse;
import com.tekkeyah.model.DTO.ProgramResponse;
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
 * ============================================================================
 */
@RestController
public class ProgramController {

    private final ProgramService service;

    public ProgramController(ProgramService service) {
        this.service = service;
    }

    @PostMapping("/api/programs")
    public ResponseEntity<ProgramResponse> create(@RequestBody CreateProgramRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req.name()));
    }

    @GetMapping("/api/programs")
    public List<ProgramResponse> all() {
        return service.findAll();
    }

    @PostMapping("/api/programs/{id}/beneficiaries/{userId}")
    public ProgramResponse enroll(@PathVariable int id, @PathVariable int userId) {
        return service.enroll(id, userId);
    }

    @PostMapping("/api/programs/{id}/distributions")
    public ResponseEntity<DistributionResponse> distribute(@PathVariable int id,
                                                           @RequestBody DistributionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.distribute(id, req));
    }

    @GetMapping("/api/distributions")
    public List<DistributionResponse> log() {
        return service.allByDate();
    }

    @GetMapping("/api/distributions/beneficiary/{userId}")
    public List<DistributionResponse> forBeneficiary(@PathVariable int userId) {
        return service.forBeneficiary(userId);
    }
}
