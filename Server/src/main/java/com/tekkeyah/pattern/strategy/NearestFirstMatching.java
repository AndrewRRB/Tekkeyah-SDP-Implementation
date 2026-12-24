package com.tekkeyah.pattern.strategy;

import java.util.Comparator;
import java.util.List;

import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;

/**
 * ============================================================================
 * PATTERN : STRATEGY  (CONCRETE STRATEGY)
 * PART    : NearestFirstMatching
 * ----------------------------------------------------------------------------
 * Sorts by t.distanceTo(v), nearest first. Useful for urgent tasks where
 * travel time matters more than what the volunteer likes doing.
 * ============================================================================
 */
public class NearestFirstMatching implements VolunteerMatchingStrategy {

    @Override
    public List<VolunteerProfile> rank(List<VolunteerProfile> eligible, Task t) {
        return eligible.stream()
                .sorted(Comparator.comparingDouble(t::distanceTo)
                        .thenComparingInt(VolunteerProfile::getVolunteerID))
                .toList();
    }
}
