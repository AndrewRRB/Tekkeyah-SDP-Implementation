package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.BeneficiaryOption;
import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.DTO.DonationResponse;
import com.tekkeyah.model.DTO.TaxDocumentRequest;
import com.tekkeyah.model.DTO.TaxDocumentResponse;
import com.tekkeyah.model.enums.DonationType;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.repository.DonationRepository;
import com.tekkeyah.service.AuthService;
import com.tekkeyah.service.UserService;
import com.tekkeyah.service.DonationServiceFacade;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
 * ============================================================================
 * PATTERN : FACADE client (the diagram's <<controller>> DonationController)
 * ----------------------------------------------------------------------------
 * Talks only to DonationServiceFacade; never to creators, payments or
 * documents directly.
 *
 *   POST /api/donations/monetary             make a monetary donation (pays)
 *   POST /api/donations/meal                 make a meal donation
 *   POST /api/donations/in-kind              make an in-kind donation
 *   GET  /api/donations/history?donorId=     donor's donations, newest first
 *   GET  /api/donations/beneficiaries        who a donation can be directed to
 *   GET  /api/donations/{id}/receipt         rendered receipt, as a download
 *   POST /api/donations/tax-documents        issue the yearly tax document
 *
 * The three POST paths are the ones Client/src/services/donationService.js
 * already calls. The diagram's donatePage(form) / taxDocumentPage(year)
 * return Views; this project's controllers are REST, so they return JSON.
 *
 * Login check: every endpoint asks the Users area's UserServiceProxy for the
 * donor first, so no login gives 401 and another user's donations give 403.
 * ============================================================================
 */
@RestController
@RequestMapping("/api/donations")
public class DonationController {

    private final DonationServiceFacade facade;
    private final AuthService authService;
    private final DonationRepository donations;

    public DonationController(DonationServiceFacade facade, AuthService authService,
                              DonationRepository donations) {
        this.facade = facade;
        this.authService = authService;
        this.donations = donations;
    }

    @PostMapping("/monetary")
    public ResponseEntity<DonationResponse> monetary(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody DonationRequest req) {
        return created(facade.donate(authService.userServiceFor(token), DonationType.MONETARY, req));
    }

    @PostMapping("/meal")
    public ResponseEntity<DonationResponse> meal(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody DonationRequest req) {
        return created(facade.donate(authService.userServiceFor(token), DonationType.MEAL, req));
    }

    @PostMapping("/in-kind")
    public ResponseEntity<DonationResponse> inKind(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody DonationRequest req) {
        return created(facade.donate(authService.userServiceFor(token), DonationType.IN_KIND, req));
    }

    @GetMapping("/history")
    public List<DonationResponse> history(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam int donorId) {
        return facade.getHistory(authService.userServiceFor(token), donorId);
    }

    @GetMapping("/beneficiaries")
    public List<BeneficiaryOption> beneficiaries(@RequestHeader(value = "Authorization", required = false) String token) {
        return facade.getBeneficiaries(authService.userServiceFor(token)); // any logged-in user
    }

    @GetMapping(value = "/{donationId}/receipt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> receipt(@RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable int donationId) {
        int ownerId = donations.findById(donationId)
                .map(d -> d.getDonor().getUser().getUserID())
                .orElseThrow(() -> new ResourceNotFoundException("donation " + donationId + " not found"));
        authService.userServiceFor(token).findUser(ownerId); // 403 unless it is the caller's donation
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + donationId + ".txt\"")
                .body(facade.getReceiptDocument(donationId));
    }

    @PostMapping("/tax-documents")
    public ResponseEntity<TaxDocumentResponse> taxDocument(@RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody TaxDocumentRequest req) {
        UserService users = authService.userServiceFor(token);
        if (req == null || req.donorId() == null || req.year() == null) {
            throw new IllegalArgumentException("donorId and year are required");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(facade.generateTaxDocument(users, req.donorId(), req.year()));
    }

    private static ResponseEntity<DonationResponse> created(DonationResponse body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}
