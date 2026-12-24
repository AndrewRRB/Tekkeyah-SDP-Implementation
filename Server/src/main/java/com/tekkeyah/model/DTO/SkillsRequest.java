package com.tekkeyah.model.DTO;

import com.tekkeyah.model.enums.Skill;

import java.util.Set;

/**
 * ============================================================================
 * PATTERN : DTO (Data Transfer Object) - feeds the DECORATOR pattern
 * PART    : What a volunteer sends to declare their skills
 * ----------------------------------------------------------------------------
 * HOW IT CONNECTS
 *   PUT /api/users/{id}/volunteer/skills -> UserService.updateSkills(...) ->
 *   VolunteerProfile.updateSkills(...), which rebuilds the volunteer's role
 *   decorator chain. PUT /api/volunteers/{id}/skills uses it too.
 * ============================================================================
 */
public record SkillsRequest(Set<Skill> skills) {
}
