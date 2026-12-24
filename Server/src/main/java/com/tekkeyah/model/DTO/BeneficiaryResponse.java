package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.BeneficiaryProfile;

import java.util.List;

public record BeneficiaryResponse(int id, String name, String email, String phone, List<String> needs,
                                  boolean verified) {

    public static BeneficiaryResponse from(BeneficiaryProfile b) {
        return new BeneficiaryResponse(b.getBeneficiaryID(), b.getUser().getName(), b.getUser().getEmail(),
                b.getUser().getPhone(), List.copyOf(b.getNeeds()), b.isVerified());
    }
}
