package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.DonationResponse;
import com.tekkeyah.model.DTO.InKindDonationRequest;
import com.tekkeyah.model.DTO.MealDonationRequest;
import com.tekkeyah.model.DTO.MonetaryDonationRequest;
import com.tekkeyah.service.AuthService;
import com.tekkeyah.service.DonationService;
import com.tekkeyah.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * ENDPOINTS (each POST goes through the FACTORY METHOD creator for its type)
 *   POST /api/donations/monetary       money via card / cash / check (STRATEGY)
 *   POST /api/donations/meal           meal donation
 *   POST /api/donations/in-kind        goods / supplies
 *   GET  /api/donations?userId={id}    one user's donations + receipts, newest first
 *   GET  /api/donations/{id}           one donation + its receipt
 * Login check (401 / 403) comes from the Users area: UserServiceProxy.
 */
@RestController
@RequestMapping("/api/donations")
public class DonationController {

    private final DonationService donationService;
    private final AuthService authService;

    public DonationController(DonationService donationService, AuthService authService) {
        this.donationService = donationService;
        this.authService = authService;
    }

    @PostMapping("/monetary")
    public ResponseEntity<DonationResponse> monetary(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody MonetaryDonationRequest req) {
        requireOwner(token, req.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(donationService.donateMoney(req));
    }

    @PostMapping("/meal")
    public ResponseEntity<DonationResponse> meal(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody MealDonationRequest req) {
        requireOwner(token, req.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(donationService.donateMeal(req));
    }

    @PostMapping("/in-kind")
    public ResponseEntity<DonationResponse> inKind(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody InKindDonationRequest req) {
        requireOwner(token, req.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(donationService.donateInKind(req));
    }

    @GetMapping
    public List<DonationResponse> history(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam int userId) {
        requireOwner(token, userId);
        return donationService.historyFor(userId);
    }

    @GetMapping("/{id}")
    public DonationResponse one(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int id) {
        DonationResponse donation = donationService.getDonation(id);
        requireOwner(token, donation.userId());
        return donation;
    }

    private void requireOwner(String token, Integer userId) {
        UserService users = authService.userServiceFor(token); // 401 when not logged in
        if (userId != null) { // a missing userId is reported by DonationService (400)
            users.findUser(userId); // 403 for another user
        }
    }
}
