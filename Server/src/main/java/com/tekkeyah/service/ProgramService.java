package com.tekkeyah.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.DTO.DistributionRequest;
import com.tekkeyah.model.DTO.DistributionResponse;
import com.tekkeyah.model.DTO.ProgramResponse;
import com.tekkeyah.model.entity.BeneficiaryProfile;
import com.tekkeyah.model.entity.Program;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.repository.ProgramRepository;
import com.tekkeyah.repository.UserRepository;

/**
 * ============================================================================
 * PART : Business logic for Program and the DistributionLog
 * ----------------------------------------------------------------------------
 * Beneficiaries are addressed by their USER id. A user becomes a beneficiary
 * through POST /api/users/{id}/beneficiary.
 * ============================================================================
 */
@Service
@Transactional
public class ProgramService {

    private final ProgramRepository programs;
    private final UserRepository users;
    private final DistributionLog log;

    public ProgramService(ProgramRepository programs, UserRepository users, DistributionLog log) {
        this.programs = programs;
        this.users = users;
        this.log = log;
    }

    public ProgramResponse create(String name) {
        return ProgramResponse.from(programs.save(new Program(name)));
    }

    @Transactional(readOnly = true)
    public List<ProgramResponse> findAll() {
        return programs.findAll().stream().map(ProgramResponse::from).toList();
    }

    public ProgramResponse enroll(int programId, int beneficiaryUserId) {
        Program p = load(programId);
        BeneficiaryProfile b = beneficiary(beneficiaryUserId);
        if (!b.isVerified()) { // same rule as donations: an admin verifies beneficiaries first
            throw new IllegalStateException("beneficiary " + beneficiaryUserId + " is not verified yet");
        }
        p.enroll(b);
        return ProgramResponse.from(p);
    }

    public DistributionResponse distribute(int programId, DistributionRequest req) {
        if (req == null || req.beneficiaryUserId() == null || req.quantity() == null) {
            throw new IllegalArgumentException("beneficiaryUserId, resource and quantity are required");
        }
        Program p = load(programId);
        LocalDateTime at = req.distributedAt();
        return DistributionResponse.from(
                log.record(p.distribute(beneficiary(req.beneficiaryUserId()), req.resource(), req.quantity(), at)));
    }

    @Transactional(readOnly = true)
    public List<DistributionResponse> allByDate() {
        return log.getAllByDate().stream().map(DistributionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DistributionResponse> forBeneficiary(int beneficiaryUserId) {
        return log.forBeneficiary(beneficiary(beneficiaryUserId)).stream()
                .map(DistributionResponse::from).toList();
    }

    private Program load(int id) {
        return programs.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("program " + id + " not found"));
    }

    private BeneficiaryProfile beneficiary(int userId) {
        User u = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("user " + userId + " not found"));
        if (u.getBeneficiaryProfile() == null) {
            throw new IllegalArgumentException("user " + userId + " is not a beneficiary");
        }
        return u.getBeneficiaryProfile();
    }
}
