package com.tekkeyah.pattern.strategy;

import java.util.List;

import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;

/**
 * ============================================================================
 * PATTERN : STRATEGY  (this interface is the STRATEGY)
 * PART    : VolunteerMatchingStrategy, in the VOLUNTEER MATCHING box
 * ----------------------------------------------------------------------------
 * Decides WHO IS ASKED FIRST for a task. VolunteerPool (the CONTEXT) filters
 * the eligible volunteers, then hands them to rank(). A new ranking rule is a
 * new class; VolunteerPool and Task do not change (Open-Closed).
 * ============================================================================
 */
public interface VolunteerMatchingStrategy {

    /** Returns the same volunteers, best match first. Must not change the input list. */
    List<VolunteerProfile> rank(List<VolunteerProfile> eligible, Task t);
}
