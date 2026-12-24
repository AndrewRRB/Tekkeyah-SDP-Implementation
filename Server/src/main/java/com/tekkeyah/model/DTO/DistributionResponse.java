package com.tekkeyah.model.DTO;

import java.time.LocalDateTime;

import com.tekkeyah.model.entity.ResourceDistribution;

/** One line of the distribution log. */
public record DistributionResponse(int id, int programId, String programName, int beneficiaryUserId,
                                   String beneficiaryName, String resource, double quantity,
                                   LocalDateTime distributedAt) {

    public static DistributionResponse from(ResourceDistribution d) {
        return new DistributionResponse(d.getDistributionID(), d.getProgram().getProgramID(),
                d.getProgram().getName(), d.getBeneficiary().getUser().getUserID(),
                d.getBeneficiary().getUser().getName(), d.getResource(), d.getQuantity(),
                d.getDistributedAt());
    }
}
