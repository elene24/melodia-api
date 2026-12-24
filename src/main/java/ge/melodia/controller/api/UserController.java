/*
 * UserController.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * REST endpoints for managing users (ADMIN only).
 */
package ge.melodia.controller.api;

import ge.melodia.dto.RoleRequest;
import ge.melodia.dto.UserRequest;
import ge.melodia.dto.UserResponse;
import ge.melodia.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * User management. SecurityConfig restricts /api/users/** to ADMIN.
 * New users are created through POST /api/auth/register.
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users (ADMIN)", description = "Manage all user accounts")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "List users (paginated)")
    public Page<UserResponse> list(@ParameterObject
            @PageableDefault(size = 10, sort = "username") Pageable pageable) {
        return userService.findAll(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one user")
    public UserResponse get(@PathVariable Long id) {
        return userService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a user")
    public UserResponse update(@PathVariable Long id,
            @Valid @RequestBody UserRequest request) {
        return userService.update(id, request);
    }

    @PutMapping("/{id}/role")
    @Operation(summary = "Change a user's role (USER or ADMIN)")
    public UserResponse changeRole(@PathVariable Long id,
            @Valid @RequestBody RoleRequest request) {
        return userService.changeRole(id, request.getRole());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a user and their playlists")
    public void delete(@PathVariable Long id) {
        userService.delete(id);
    }
}
