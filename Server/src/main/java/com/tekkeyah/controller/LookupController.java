package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.LookupResponse;
import com.tekkeyah.service.LookupTableService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GET /api/lookups/{type}   the active entries of one lookup table, e.g. PAYMENT_METHOD
 *
 * The forms fill their choices from here, so what an admin adds or deactivates shows
 * up everywhere. No login: the sign-up form needs the notification channels.
 */
@RestController
@RequestMapping("/api/lookups")
public class LookupController {

    private final LookupTableService lookups;

    public LookupController(LookupTableService lookups) {
        this.lookups = lookups;
    }

    @GetMapping("/{type}")
    public List<LookupResponse> active(@PathVariable String type) {
        return lookups.findAll(type, false).stream().map(LookupResponse::from).toList();
    }
}
