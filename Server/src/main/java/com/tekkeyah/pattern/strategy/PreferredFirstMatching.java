package com.tekkeyah.pattern.strategy;

import java.util.Comparator;
import java.util.List;

import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;

/**
 * ============================================================================
 * PATTERN : STRATEGY  (CONCRETE STRATEGY, the default)
 * PART    : PreferredFirstMatching
 * ----------------------------------------------------------------------------
 * Volunteers who prefer the task's event type (v.prefers(t)) come first.
 * Inside each group the nearest comes first, so the order is always the same.
 * ============================================================================
 */
public class PreferredFirstMatching implements VolunteerMatchingStrategy {

    @Override
    public List<VolunteerProfile> rank(List<VolunteerProfile> eligible, Task t) {
        return eligible.stream()
                .sorted(Comparator.comparing((VolunteerProfile v) -> !v.prefers(t))
                        .thenComparingDouble(t::distanceTo)
                        .thenComparingInt(VolunteerProfile::getVolunteerID))
                .toList();
    }
}
