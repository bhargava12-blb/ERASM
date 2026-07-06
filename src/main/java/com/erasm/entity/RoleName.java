package com.erasm.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

/**
 * The fixed set of roles supported by ERASM.
 * Every user in the system is tied to exactly one of these roles.
 */
public enum RoleName {
    ADMIN,
    DELIVERY_MANAGER,
    RESOURCE_MANAGER,
    EMPLOYEE,
    AUDITOR;

    /**
     * Lenient factory used by Jackson when binding incoming JSON to this enum
     * (e.g. the "role" field of {@code AssignRoleRequest}). Accepts any casing
     * and either spaces, hyphens or underscores as word separators, so all of
     * the following resolve to RESOURCE_MANAGER: "RESOURCE_MANAGER",
     * "resource_manager", "Resource Manager", "resource manager",
     * "resource-manager". Plain role names such as "employee" / "Employee" /
     * "EMPLOYEE" all resolve to EMPLOYEE.
     */
    @JsonCreator
    public static RoleName fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Role must not be blank. Valid roles are: ADMIN, DELIVERY_MANAGER, RESOURCE_MANAGER, EMPLOYEE, AUDITOR");
        }

        String normalized = value.trim().toUpperCase().replaceAll("[\\s_-]+", "_");

        try {
            return RoleName.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid role '" + value + "'. Valid roles are: ADMIN, DELIVERY_MANAGER, RESOURCE_MANAGER, EMPLOYEE, AUDITOR");
        }
    }
}
