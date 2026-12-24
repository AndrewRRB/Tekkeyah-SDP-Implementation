package com.tekkeyah.model.DTO;

import java.util.List;
import java.util.Set;

import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;
import com.tekkeyah.model.enums.Permission;
import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.pattern.decorator.VolunteerRole;
import com.tekkeyah.pattern.decorator.VolunteerRoleType;

/**
 * What the server sends back about a volunteer. roleTitle, roles,
 * responsibilities and permissions all come from the DECORATOR chain
 * (VolunteerProfile.getRole()).
 */
public record VolunteerResponse(
        int userId,
        String name,
        boolean available,
        Set<Skill> skills,
        String roleTitle,
        List<VolunteerRoleType> roles,
        List<String> responsibilities,
        Set<Permission> permissions,
        double totalHours,
        Set<String> preferredEventTypes,
        LocationDto location,
        List<Integer> taskIds) {

    public static VolunteerResponse from(VolunteerProfile v) {
        VolunteerRole role = v.getRole();
        return new VolunteerResponse(
                v.getUser().getUserID(),
                v.getUser().getName(),
                v.isAvailable(),
                Set.copyOf(v.getSkills()),
                role.getTitle(),
                VolunteerRoleType.decompose(role),
                role.getResponsibilities(),
                Set.copyOf(role.getPermissions()),
                v.getTotalHours(),
                Set.copyOf(v.getPreferredEventTypes()),
                LocationDto.from(v.getLocation()),
                v.getTasks().stream().map(Task::getTaskID).toList());
    }
}
