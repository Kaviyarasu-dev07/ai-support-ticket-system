package com.ticketsystem.controller;

import com.ticketsystem.dto.DashboardStatsResponse;
import com.ticketsystem.dto.UpdateUserRoleRequest;
import com.ticketsystem.dto.UserResponse;
import com.ticketsystem.entity.Role;
import com.ticketsystem.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin-only REST endpoints for managing users and viewing dashboard statistics.
 * Class-level @PreAuthorize ensures every endpoint inside requires ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // List all users, or filter by role (e.g., GET /api/admin/users?role=AGENT)
    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getUsers(@RequestParam(required = false) Role role) {
        return ResponseEntity.ok(adminService.getUsers(role));
    }

    // Promote/demote a user (e.g., USER -> AGENT or ADMIN)
    @PatchMapping("/users/{id}/role")
    public ResponseEntity<UserResponse> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(adminService.updateUserRole(id, request, authentication.getName()));
    }

    // Summary counts for the admin dashboard
    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsResponse> getDashboardStats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }
}
