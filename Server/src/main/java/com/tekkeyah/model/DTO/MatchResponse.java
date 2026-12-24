package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;

/**
 * One line of a task's ranked volunteer list (STRATEGY output).
 * distanceKm is null when the distance is unknown.
 */
public record MatchResponse(int rank, int userId, String name, String roleTitle,
                            Double distanceKm, boolean prefersEventType) {

    public static MatchResponse from(int rank, VolunteerProfile v, Task t) {
        double d = t.distanceTo(v);
        return new MatchResponse(rank, v.getUser().getUserID(), v.getUser().getName(),
                v.getRole().getTitle(),
                Double.isInfinite(d) ? null : Math.round(d * 10) / 10.0,
                v.prefers(t));
    }
}
