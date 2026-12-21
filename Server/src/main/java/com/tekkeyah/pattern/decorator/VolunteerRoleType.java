package com.tekkeyah.pattern.decorator;

import com.tekkeyah.model.enums.Skill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * ============================================================================
 * PATTERN : DECORATOR  (builds the decorator chain)
 * PART    : <<enumeration>> VolunteerRoleType
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   One constant per concrete decorator, each unlocked by one Skill:
 *     DRIVER (requiredSkill = DRIVING)   COOK (requiredSkill = COOKING)
 *   A volunteer's role is never set by hand: roleFor(skills) rebuilds it.
 *
 * ADDING A ROLE
 *   Write one new XxxRole decorator and add one constant here. Nothing else
 *   changes (VolunteerProfile, the API and the tests keep working).
 * ============================================================================
 */
public enum VolunteerRoleType {

    DRIVER(DriverRole.class, DriverRole::new, Skill.DRIVING),
    COOK(CookRole.class, CookRole::new, Skill.COOKING);

    private final Class<? extends VolunteerRoleDecorator> decoratorClass;
    private final UnaryOperator<VolunteerRole> wrapper;
    private final Skill requiredSkill;

    VolunteerRoleType(Class<? extends VolunteerRoleDecorator> decoratorClass,
                      UnaryOperator<VolunteerRole> wrapper,
                      Skill requiredSkill) {
        this.decoratorClass = decoratorClass;
        this.wrapper = wrapper;
        this.requiredSkill = requiredSkill;
    }

    public Skill getRequiredSkill() {
        return requiredSkill;
    }

    /** Wraps r with this type's decorator. */
    public VolunteerRole decorate(VolunteerRole r) {
        return wrapper.apply(r);
    }

    /**
     * BasicVolunteerRole wrapped by every role whose required skill is present,
     * in declaration order (so the result is always the same).
     */
    public static VolunteerRole roleFor(Set<Skill> skills) {
        VolunteerRole role = new BasicVolunteerRole();
        if (skills == null) {
            return role;
        }
        for (VolunteerRoleType type : values()) {
            if (skills.contains(type.requiredSkill)) {
                role = type.decorate(role);
            }
        }
        return role;
    }

    /** Reads a chain back as types, innermost first (used in API responses). */
    public static List<VolunteerRoleType> decompose(VolunteerRole r) {
        List<VolunteerRoleType> types = new ArrayList<>();
        VolunteerRole current = r;
        while (current instanceof VolunteerRoleDecorator decorator) {
            types.add(of(decorator));
            current = decorator.getInner();
        }
        if (!(current instanceof BasicVolunteerRole)) {
            throw new IllegalArgumentException(
                    "Role chain must end in BasicVolunteerRole but ended in " + current);
        }
        Collections.reverse(types);
        return List.copyOf(types);
    }

    private static VolunteerRoleType of(VolunteerRoleDecorator decorator) {
        for (VolunteerRoleType type : values()) {
            if (type.decoratorClass == decorator.getClass()) {
                return type;
            }
        }
        throw new IllegalArgumentException(
                "No VolunteerRoleType registered for " + decorator.getClass().getName());
    }
}
