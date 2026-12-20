package com.ticketsystem.dto;

import com.ticketsystem.entity.Role;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request body for promoting or changing a user's role (ADMIN only).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRoleRequest {

    @NotNull(message = "Role is required (USER, AGENT, or ADMIN)")
    private Role role;
}
