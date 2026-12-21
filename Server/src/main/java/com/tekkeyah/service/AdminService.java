package com.tekkeyah.service;

import com.tekkeyah.exception.AccessDeniedException;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.exception.UnauthorizedException;
import com.tekkeyah.model.DTO.AdminHistoryResponse;
import com.tekkeyah.model.DTO.BeneficiaryResponse;
import com.tekkeyah.model.DTO.LookupRequest;
import com.tekkeyah.model.DTO.LookupResponse;
import com.tekkeyah.model.DTO.LookupTypeResponse;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.BeneficiaryProfile;
import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.model.lookup.LookupType;
import com.tekkeyah.pattern.command.ActivateLookupCommand;
import com.tekkeyah.pattern.command.AddLookupCommand;
import com.tekkeyah.pattern.command.AdminCommand;
import com.tekkeyah.pattern.command.AdminControlPanel;
import com.tekkeyah.pattern.command.DeactivateLookupCommand;
import com.tekkeyah.pattern.command.DeleteLookupCommand;
import com.tekkeyah.pattern.command.UpdateLookupCommand;
import com.tekkeyah.pattern.command.VerifyBeneficiaryCommand;
import com.tekkeyah.repository.BeneficiaryProfileRepository;
import com.tekkeyah.security.LoginTokens;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ============================================================================
 * PATTERN : COMMAND (builds the commands for the CLIENT, Admin)
 * PART    : Everything the admin pages can do
 * ----------------------------------------------------------------------------
 * Every method takes the login token first and refuses anyone who is not an
 * Admin. A change is always: build the command, then admin.perform(command).
 * Reading data is not a command, because there is nothing to undo.
 *
 * THE PANELS
 *   Admin is loaded from the database on every request, but its undo history
 *   must survive between requests. So the panels are kept here, one per admin,
 *   and given back to the Admin when it is loaded (the same idea as
 *   RealUserService restoring the NotificationStrategy). The history is in
 *   memory: a server restart clears it, the changes themselves stay.
 * ============================================================================
 */
@Service
@Transactional
public class AdminService {

    private final LoginTokens loginTokens;
    private final RealUserService users;
    private final LookupTableService lookups;
    private final BeneficiaryProfileRepository beneficiaries;
    private final Map<Integer, AdminControlPanel> panels = new ConcurrentHashMap<>();

    public AdminService(LoginTokens loginTokens, RealUserService users, LookupTableService lookups,
                        BeneficiaryProfileRepository beneficiaries) {
        this.loginTokens = loginTokens;
        this.users = users;
        this.lookups = lookups;
        this.beneficiaries = beneficiaries;
    }

    // ------------------------------- LOOKUPS -------------------------------

    @Transactional(readOnly = true)
    public List<LookupTypeResponse> getLookupTypes(String token) {
        currentAdmin(token);
        return Arrays.stream(LookupType.values()).map(LookupTypeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LookupResponse> getLookups(String token, String type, boolean includeInactive) {
        currentAdmin(token);
        return lookups.findAll(type, includeInactive).stream().map(LookupResponse::from).toList();
    }

    public AdminHistoryResponse addLookup(String token, LookupRequest req) {
        Admin admin = currentAdmin(token);
        LookupEntry entry = LookupType.from(req.type())
                .create(req.name(), req.description(), req.details() == null ? Map.of() : req.details());
        return perform(admin, new AddLookupCommand(lookups, entry));
    }

    public AdminHistoryResponse updateLookup(String token, int id, LookupRequest req) {
        Admin admin = currentAdmin(token);
        if (req.name() == null || req.name().isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return perform(admin, new UpdateLookupCommand(lookups, lookups.find(id), req.name(), req.description()));
    }

    public AdminHistoryResponse deactivateLookup(String token, int id) {
        Admin admin = currentAdmin(token);
        return perform(admin, new DeactivateLookupCommand(lookups, lookups.find(id)));
    }

    public AdminHistoryResponse activateLookup(String token, int id) {
        Admin admin = currentAdmin(token);
        return perform(admin, new ActivateLookupCommand(lookups, lookups.find(id)));
    }

    public AdminHistoryResponse deleteLookup(String token, int id) {
        Admin admin = currentAdmin(token);
        return perform(admin, new DeleteLookupCommand(lookups, lookups.find(id)));
    }

    // ---------------------------- BENEFICIARIES ----------------------------

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> getBeneficiaries(String token) {
        currentAdmin(token);
        return beneficiaries.findAllByOrderByVerifiedAscUser_NameAsc().stream()
                .map(BeneficiaryResponse::from).toList();
    }

    public AdminHistoryResponse verifyBeneficiary(String token, int id) {
        Admin admin = currentAdmin(token);
        BeneficiaryProfile beneficiary = beneficiaries.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("beneficiary " + id + " not found"));
        return perform(admin, new VerifyBeneficiaryCommand(beneficiaries, beneficiary));
    }

    // --------------------------------- UNDO --------------------------------

    @Transactional(readOnly = true)
    public AdminHistoryResponse getHistory(String token) {
        return AdminHistoryResponse.from(currentAdmin(token).getPanel());
    }

    public AdminHistoryResponse undo(String token) {
        Admin admin = currentAdmin(token);
        admin.undoLast();
        return AdminHistoryResponse.from(admin.getPanel());
    }

    public AdminHistoryResponse redo(String token) {
        Admin admin = currentAdmin(token);
        admin.redoLast();
        return AdminHistoryResponse.from(admin.getPanel());
    }

    // -------------------------------- helpers ------------------------------

    private AdminHistoryResponse perform(Admin admin, AdminCommand command) {
        admin.perform(command);
        return AdminHistoryResponse.from(admin.getPanel());
    }

    /** 401 when not logged in, 403 when logged in as anyone but an admin. */
    private Admin currentAdmin(String token) {
        int userId = loginTokens.userIdFor(token);
        try {
            if (users.findUser(userId) instanceof Admin admin) {
                admin.setPanel(panels.computeIfAbsent(userId, id -> new AdminControlPanel()));
                return admin;
            }
        } catch (ResourceNotFoundException e) {
            throw new UnauthorizedException("this account no longer exists");
        }
        throw new AccessDeniedException("only an admin can do this");
    }
}
