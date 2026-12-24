package com.tekkeyah.controller;

import com.tekkeyah.model.DTO.AdminHistoryResponse;
import com.tekkeyah.model.DTO.BeneficiaryResponse;
import com.tekkeyah.model.DTO.LookupRequest;
import com.tekkeyah.model.DTO.LookupResponse;
import com.tekkeyah.model.DTO.LookupTypeResponse;
import com.tekkeyah.service.AdminService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * ============================================================================
 * ENDPOINTS (all need an admin's login token: 401 without one, 403 for others)
 *   GET    /api/admin/lookup-types                  tables and their form fields
 *   GET    /api/admin/lookups?type=CITY             entries, inactive ones too
 *   POST   /api/admin/lookups                       AddLookupCommand
 *   PUT    /api/admin/lookups/{id}                  UpdateLookupCommand
 *   POST   /api/admin/lookups/{id}/deactivate       DeactivateLookupCommand
 *   POST   /api/admin/lookups/{id}/activate         ActivateLookupCommand
 *   DELETE /api/admin/lookups/{id}                  DeleteLookupCommand
 *   GET    /api/admin/beneficiaries                 unverified ones first
 *   POST   /api/admin/beneficiaries/{id}/verify     VerifyBeneficiaryCommand
 *   GET    /api/admin/history                       what can be undone / redone
 *   POST   /api/admin/undo , /api/admin/redo
 *
 * Every change answers with the new history, so the page can update its
 * Undo and Redo buttons without a second request.
 * ============================================================================
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final String AUTH = "Authorization";

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/lookup-types")
    public List<LookupTypeResponse> lookupTypes(@RequestHeader(value = AUTH, required = false) String token) {
        return admin.getLookupTypes(token);
    }

    @GetMapping("/lookups")
    public List<LookupResponse> lookups(@RequestHeader(value = AUTH, required = false) String token,
                                        @RequestParam("type") String type,
                                        @RequestParam(value = "includeInactive", defaultValue = "true") boolean includeInactive) {
        return admin.getLookups(token, type, includeInactive);
    }

    @PostMapping("/lookups")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminHistoryResponse add(@RequestHeader(value = AUTH, required = false) String token,
                                    @RequestBody LookupRequest req) {
        return admin.addLookup(token, req);
    }

    @PutMapping("/lookups/{id}")
    public AdminHistoryResponse update(@RequestHeader(value = AUTH, required = false) String token,
                                       @PathVariable("id") int id, @RequestBody LookupRequest req) {
        return admin.updateLookup(token, id, req);
    }

    @PostMapping("/lookups/{id}/deactivate")
    public AdminHistoryResponse deactivate(@RequestHeader(value = AUTH, required = false) String token,
                                           @PathVariable("id") int id) {
        return admin.deactivateLookup(token, id);
    }

    @PostMapping("/lookups/{id}/activate")
    public AdminHistoryResponse activate(@RequestHeader(value = AUTH, required = false) String token,
                                         @PathVariable("id") int id) {
        return admin.activateLookup(token, id);
    }

    @DeleteMapping("/lookups/{id}")
    public AdminHistoryResponse delete(@RequestHeader(value = AUTH, required = false) String token,
                                       @PathVariable("id") int id) {
        return admin.deleteLookup(token, id);
    }

    @GetMapping("/beneficiaries")
    public List<BeneficiaryResponse> beneficiaries(@RequestHeader(value = AUTH, required = false) String token) {
        return admin.getBeneficiaries(token);
    }

    @PostMapping("/beneficiaries/{id}/verify")
    public AdminHistoryResponse verify(@RequestHeader(value = AUTH, required = false) String token,
                                       @PathVariable("id") int id) {
        return admin.verifyBeneficiary(token, id);
    }

    @GetMapping("/history")
    public AdminHistoryResponse history(@RequestHeader(value = AUTH, required = false) String token) {
        return admin.getHistory(token);
    }

    @PostMapping("/undo")
    public AdminHistoryResponse undo(@RequestHeader(value = AUTH, required = false) String token) {
        return admin.undo(token);
    }

    @PostMapping("/redo")
    public AdminHistoryResponse redo(@RequestHeader(value = AUTH, required = false) String token) {
        return admin.redo(token);
    }
}
