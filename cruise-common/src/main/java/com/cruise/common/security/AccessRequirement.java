package com.cruise.common.security;

import com.cruise.common.enums.Role;
import java.util.Objects;
import java.util.Set;

public record AccessRequirement(Mode mode, Permission permission, Set<Permission> allowedPermissions) {
    public enum Mode { PUBLIC, AUTHENTICATED, PERMISSION, DENY }

    public AccessRequirement(Mode mode, Permission permission) {
        this(mode, permission, permission == null ? Set.of() : Set.of(permission));
    }

    public static AccessRequirement publicAccess() { return new AccessRequirement(Mode.PUBLIC, null, Set.of()); }
    public static AccessRequirement authenticated() { return new AccessRequirement(Mode.AUTHENTICATED, null, Set.of()); }

    public static AccessRequirement require(Permission permission) {
        Objects.requireNonNull(permission);
        return new AccessRequirement(Mode.PERMISSION, permission, Set.of(permission));
    }

    public static AccessRequirement requireAny(Permission primary, Permission... others) {
        Objects.requireNonNull(primary);
        var set = java.util.EnumSet.of(primary, others);
        return new AccessRequirement(Mode.PERMISSION, primary, Set.copyOf(set));
    }

    public static AccessRequirement deny() { return new AccessRequirement(Mode.DENY, null, Set.of()); }

    public boolean allows(Role role) {
        if (mode == Mode.PUBLIC) return true;
        if (mode == Mode.AUTHENTICATED) return role != null;
        if (mode == Mode.DENY) return false;
        return allowedPermissions.stream().anyMatch(p -> RolePermissions.allows(role, p));
    }
}
