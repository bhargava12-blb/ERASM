package com.erasm.dto.request;

import com.erasm.entity.RoleName;
import jakarta.validation.constraints.NotNull;

public class AssignRoleRequest {

    @NotNull(message = "Role is required")
    private RoleName role;

    public RoleName getRole() {
        return role;
    }

    public void setRole(RoleName role) {
        this.role = role;
    }
}
