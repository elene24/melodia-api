/*
 * RoleRequest.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Incoming data for changing a user's role.
 */
package ge.melodia.dto;

import ge.melodia.entity.Role;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Validated request body for PUT /api/users/{id}/role.
 */
@Getter
@Setter
@NoArgsConstructor
public class RoleRequest {

    @NotNull(message = "Role is required (USER or ADMIN)")
    private Role role;
}
