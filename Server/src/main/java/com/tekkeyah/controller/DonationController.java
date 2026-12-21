package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.BeneficiaryOption;
import com.tekkeyah.model.DTO.DonationResponse;
import com.tekkeyah.model.DTO.InKindDonationRequest;
import com.tekkeyah.model.DTO.MealDonationRequest;
import com.tekkeyah.model.DTO.MonetaryDonationRequest;
import com.tekkeyah.model.DTO.TaxDocumentRequest;
import com.tekkeyah.model.DTO.TaxDocumentResponse;
import com.tekkeyah.pattern.facade.DonationServiceFacade;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
 *   GET  /api/donations/{id}/receipt   receipt text download (TEMPLATE METHOD)
 *   GET  /api/donations/beneficiaries  who a gift can be directed to
 *   POST /api/donations/tax-documents  yearly tax document {userId, year} (TEMPLATE METHOD)
 * Talks only to DonationServiceFacade (FACADE).
 */
@RestController
@RequestMapping("/api/donations")
public class DonationController {

    private final DonationServiceFacade donationService;

    public DonationController(DonationServiceFacade donationService) {
        this.donationService = donationService;
    }

    @PostMapping("/monetary")
    public ResponseEntity<DonationResponse> monetary(@RequestBody MonetaryDonationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(donationService.donateMoney(req));
    }

    @PostMapping("/meal")
    public ResponseEntity<DonationResponse> meal(@RequestBody MealDonationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(donationService.donateMeal(req));
    }

    @PostMapping("/in-kind")
    public ResponseEntity<DonationResponse> inKind(@RequestBody InKindDonationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(donationService.donateInKind(req));
    }

    @GetMapping
    public List<DonationResponse> history(@RequestParam int userId) {
        return donationService.getHistory(userId);
    }

    @GetMapping("/{id}")
    public DonationResponse one(@PathVariable int id) {
        return donationService.getDonation(id);
    }

    @GetMapping("/beneficiaries")
    public List<BeneficiaryOption> beneficiaries() {
        return donationService.getBeneficiaries();
    }

    /** The receipt rendered by the Template Method, as a text download. */
    @GetMapping(value = "/{id}/receipt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> receipt(@PathVariable int id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + id + ".txt\"")
                .body(donationService.getReceiptDocument(id));
    }

    @PostMapping("/tax-documents")
    public ResponseEntity<TaxDocumentResponse> taxDocument(@RequestBody TaxDocumentRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("request body is required");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(donationService.generateTaxDocument(req.userId(), req.year()));
    }
}
