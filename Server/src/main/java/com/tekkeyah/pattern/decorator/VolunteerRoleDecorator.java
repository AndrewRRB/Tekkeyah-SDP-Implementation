package com.tekkeyah.pattern.decorator;

import com.tekkeyah.model.enums.Permission;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * ============================================================================
 * PATTERN : DECORATOR  (abstract DECORATOR)
 * PART    : VolunteerRoleDecorator {abstract}
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   Holds the wrapped role ("# inner: VolunteerRole" in the diagram) and
 *   forwards every call to it by default. A concrete decorator overrides a
 *   method to return the inner result PLUS its own additions.
 *
 * WHY DECORATOR
 *   A volunteer can be a Driver, a Cook, or both. With subclasses that would
 *   need DriverCook, CookDriver... one class per combination. With decorators
 *   each role is one class and they stack: new CookRole(new DriverRole(base)).
 * ============================================================================
 */
public abstract class VolunteerRoleDecorator implements VolunteerRole {

    protected final VolunteerRole inner;

    protected VolunteerRoleDecorator(VolunteerRole inner) {
        this.inner = Objects.requireNonNull(inner, "inner role must not be null");
    }

    @Override
    public String getTitle() {
        return inner.getTitle();
    }

    @Override
    public List<String> getResponsibilities() {
        return inner.getResponsibilities();
    }

    @Override
    public Set<Permission> getPermissions() {
        return inner.getPermissions();
    }

    /** The role this decorator wraps (used by VolunteerRoleType.decompose). */
    public VolunteerRole getInner() {
        return inner;
    }

    /** Helper for subclasses: inner title plus this decorator's title. */
    protected String appendTitle(String title) {
        return inner.getTitle() + ", " + title;
    }

    /** Helper for subclasses: inner responsibilities plus this decorator's own. */
    protected List<String> appendResponsibilities(String... extra) {
        List<String> all = new ArrayList<>(inner.getResponsibilities());
        all.addAll(List.of(extra));
        return List.copyOf(all);
    }

    /** Helper for subclasses: inner permissions plus this decorator's own. */
    protected Set<Permission> appendPermissions(Permission first, Permission... rest) {
        Set<Permission> all = EnumSet.noneOf(Permission.class);
        all.addAll(inner.getPermissions());
        all.add(first);
        all.addAll(List.of(rest));
        return all;
    }
}
