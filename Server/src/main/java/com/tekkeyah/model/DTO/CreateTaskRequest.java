package com.tekkeyah.model.DTO;

import java.util.Set;

import com.tekkeyah.model.enums.Skill;

/** Body of POST /api/tasks. eventId and location are optional; slots defaults to 1. */
public record CreateTaskRequest(String title, Integer eventId, Set<Skill> requiredSkills,
                                Integer slots, LocationDto location) {
}
