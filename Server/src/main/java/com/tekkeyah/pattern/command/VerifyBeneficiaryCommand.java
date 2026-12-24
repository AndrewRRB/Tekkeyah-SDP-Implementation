package com.tekkeyah.pattern.command;

import com.tekkeyah.model.entity.BeneficiaryProfile;
import com.tekkeyah.repository.BeneficiaryProfileRepository;

/** COMMAND (ConcreteCommand): marks a beneficiary as verified. Undo takes the mark away. */
public class VerifyBeneficiaryCommand implements AdminCommand {

    private final BeneficiaryProfileRepository repository;
    private final BeneficiaryProfile beneficiary;
    private final String name;

    public VerifyBeneficiaryCommand(BeneficiaryProfileRepository repository, BeneficiaryProfile beneficiary) {
        this.repository = repository;
        this.beneficiary = beneficiary;
        this.name = beneficiary.getUser().getName();
    }

    @Override
    public void execute() {
        BeneficiaryProfile current = repository.findById(beneficiary.getBeneficiaryID())
                .orElseThrow(() -> new IllegalStateException(name + " no longer has a beneficiary account"));
        if (current.isVerified()) {
            throw new IllegalStateException(name + " is already verified");
        }
        current.setVerified(true);
        repository.saveAndFlush(current);
    }

    /** Does nothing when the beneficiary deleted their account in the meantime. */
    @Override
    public void undo() {
        repository.findById(beneficiary.getBeneficiaryID()).ifPresent(current -> {
            current.setVerified(false);
            repository.saveAndFlush(current);
        });
    }

    @Override
    public String getDescription() {
        return "Verify beneficiary " + name;
    }
}
