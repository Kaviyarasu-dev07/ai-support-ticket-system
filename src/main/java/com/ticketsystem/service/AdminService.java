package com.ticketsystem.service;

import com.ticketsystem.dto.DashboardStatsResponse;
import com.ticketsystem.dto.UpdateUserRoleRequest;
import com.ticketsystem.dto.UserResponse;
import com.ticketsystem.entity.Priority;
import com.ticketsystem.entity.Role;
import com.ticketsystem.entity.TicketStatus;
import com.ticketsystem.entity.User;
import com.ticketsystem.exception.BadRequestException;
import com.ticketsystem.exception.ResourceNotFoundException;
import com.ticketsystem.repository.TicketRepository;
import com.ticketsystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin-only business logic for user management and dashboard statistics.
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;

    @Transactional(readOnly = true)
    public List<UserResponse> getUsers(Role role) {
        List<User> users = (role != null)
                ? userRepository.findByRoleOrderByCreatedAtDesc(role)
                : userRepository.findAllByOrderByCreatedAtDesc();

        return users.stream().map(this::toUserResponse).toList();
    }

    @Transactional
    public UserResponse updateUserRole(Long userId, UpdateUserRoleRequest request, String adminEmail) {
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        // Safety guard: prevent an admin from accidentally demoting their own account
        if (targetUser.getEmail().equalsIgnoreCase(adminEmail) && request.getRole() != Role.ADMIN) {
            throw new BadRequestException("You cannot remove ADMIN role from your own account");
        }

        targetUser.setRole(request.getRole());
        return toUserResponse(userRepository.save(targetUser));
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        return DashboardStatsResponse.builder()
                .totalTickets(ticketRepository.count())
                .openTickets(ticketRepository.countByStatus(TicketStatus.OPEN))
                .inProgressTickets(ticketRepository.countByStatus(TicketStatus.IN_PROGRESS))
                .resolvedTickets(ticketRepository.countByStatus(TicketStatus.RESOLVED))
                .closedTickets(ticketRepository.countByStatus(TicketStatus.CLOSED))
                .unassignedTickets(ticketRepository.countByAssignedToIsNull())
                .lowPriorityTickets(ticketRepository.countByPriority(Priority.LOW))
                .mediumPriorityTickets(ticketRepository.countByPriority(Priority.MEDIUM))
                .highPriorityTickets(ticketRepository.countByPriority(Priority.HIGH))
                .totalUsers(userRepository.count())
                .totalAgents(userRepository.countByRole(Role.AGENT))
                .totalAdmins(userRepository.countByRole(Role.ADMIN))
                .build();
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
