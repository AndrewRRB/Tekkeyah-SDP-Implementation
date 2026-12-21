package com.tekkeyah.pattern.decorator;

import com.tekkeyah.model.enums.Permission;

import java.util.List;
import java.util.Set;

/**
 * ============================================================================
 * PATTERN : DECORATOR  (this interface is the COMPONENT)
 * PART    : VolunteerRole, in the VOLUNTEER ROLES box of the diagram
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   What a volunteer is allowed and expected to do. Extra duties and
 *   permissions are added at runtime by wrapping a BasicVolunteerRole in
 *   VolunteerRoleDecorators (DriverRole, CookRole), never by subclassing.
 *
 * HOW IT CONNECTS
 *   VolunteerProfile.getRole() returns one of these, built from the
 *   volunteer's skills by VolunteerRoleType.roleFor(skills).
 * ============================================================================
 */
public interface VolunteerRole {

    String getTitle();

    List<String> getResponsibilities();

    Set<Permission> getPermissions();
}
