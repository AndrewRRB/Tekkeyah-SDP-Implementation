package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.DTO.DonationResponse;
import com.tekkeyah.model.DTO.TaxDocumentRequest;
import com.tekkeyah.model.DTO.TaxDocumentResponse;
import com.tekkeyah.model.enums.DonationType;
import com.tekkeyah.service.DonationServiceFacade;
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
 *   GET  /api/donations/{id}/receipt         rendered receipt, as a download
 *   POST /api/donations/tax-documents        issue the yearly tax document
 *
 * The three POST paths are the ones Client/src/services/donationService.js
 * already calls. The diagram's donatePage(form) / taxDocumentPage(year)
 * return Views; this project's controllers are REST, so they return JSON.
 * ============================================================================
 */
@RestController
@RequestMapping("/api/donations")
public class DonationController {

    private final DonationServiceFacade facade;

    public DonationController(DonationServiceFacade facade) {
        this.facade = facade;
    }

    @PostMapping("/monetary")
    public ResponseEntity<DonationResponse> monetary(@RequestBody DonationRequest req) {
        return created(facade.donate(DonationType.MONETARY, req));
    }

    @PostMapping("/meal")
    public ResponseEntity<DonationResponse> meal(@RequestBody DonationRequest req) {
        return created(facade.donate(DonationType.MEAL, req));
    }

    @PostMapping("/in-kind")
    public ResponseEntity<DonationResponse> inKind(@RequestBody DonationRequest req) {
        return created(facade.donate(DonationType.IN_KIND, req));
    }

    @GetMapping("/history")
    public List<DonationResponse> history(@RequestParam int donorId) {
        return facade.getHistory(donorId);
    }

    @GetMapping(value = "/{donationId}/receipt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> receipt(@PathVariable int donationId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + donationId + ".txt\"")
                .body(facade.getReceiptDocument(donationId));
    }

    @PostMapping("/tax-documents")
    public ResponseEntity<TaxDocumentResponse> taxDocument(@RequestBody TaxDocumentRequest req) {
        if (req == null || req.donorId() == null || req.year() == null) {
            throw new IllegalArgumentException("donorId and year are required");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(facade.generateTaxDocument(req.donorId(), req.year()));
    }

    private static ResponseEntity<DonationResponse> created(DonationResponse body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}
