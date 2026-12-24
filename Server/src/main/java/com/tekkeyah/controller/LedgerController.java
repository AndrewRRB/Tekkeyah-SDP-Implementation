package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.LedgerStatsResponse;
import com.tekkeyah.service.DonationServiceFacade;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/ledger/stats: the totals on the landing page. Open to everyone. */
@RestController
@RequestMapping("/api/ledger")
public class LedgerController {

    private final DonationServiceFacade donations;

    public LedgerController(DonationServiceFacade donations) {
        this.donations = donations;
    }

    @GetMapping("/stats")
    public LedgerStatsResponse stats() {
        return donations.getLedgerStats();
    }
}
