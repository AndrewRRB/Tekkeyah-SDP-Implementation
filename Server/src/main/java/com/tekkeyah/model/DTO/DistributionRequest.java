package com.tekkeyah.model.DTO;

import java.time.LocalDateTime;

/** Body of POST /api/programs/{id}/distributions. distributedAt defaults to now. */
public record DistributionRequest(Integer beneficiaryUserId, String resource, Double quantity,
                                  LocalDateTime distributedAt) {
}
