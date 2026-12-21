package com.ticketsystem.service;

import com.ticketsystem.dto.AiTriageRequest;
import com.ticketsystem.dto.AiTriageResponse;
import com.ticketsystem.dto.AssignTicketRequest;
import com.ticketsystem.dto.CreateTicketRequest;
import com.ticketsystem.dto.TicketResponse;
import com.ticketsystem.dto.UpdateTicketRequest;
import com.ticketsystem.dto.UpdateTicketStatusRequest;
import com.ticketsystem.entity.Priority;
import com.ticketsystem.entity.Role;
import com.ticketsystem.entity.Ticket;
import com.ticketsystem.entity.TicketStatus;
import com.ticketsystem.entity.User;
import com.ticketsystem.exception.BadRequestException;
import com.ticketsystem.exception.ResourceNotFoundException;
import com.ticketsystem.repository.CommentRepository;
import com.ticketsystem.repository.TicketRepository;
import com.ticketsystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for creating, viewing, filtering, updating, assigning, and deleting tickets.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TicketService {

    private static final String DEFAULT_CATEGORY = "GENERAL";
    private static final Priority DEFAULT_PRIORITY = Priority.MEDIUM;

    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final AiService aiService;

    // Intentionally NOT @Transactional so we don't hold a DB connection open during an AI HTTP call
    public TicketResponse createTicket(CreateTicketRequest request, String userEmail) {
        User creator = findUserByEmail(userEmail);

        String title = request.getTitle().trim();
        String description = request.getDescription().trim();

        String category = (request.getCategory() != null && !request.getCategory().isBlank())
                ? request.getCategory().trim()
                : null;
        Priority priority = request.getPriority();

        // Call AI suggestion service only when category or priority is missing
        if (category == null || priority == null) {
            AiTriageResponse suggestion = null;
            try {
                suggestion = aiService.triageTicket(new AiTriageRequest(title, description));
            } catch (Exception ex) {
                log.warn("AI suggestion failed during ticket creation ({}); using GENERAL/MEDIUM",
                        ex.getClass().getSimpleName());
            }

            boolean usedLiveAi = suggestion != null && "AI".equals(suggestion.getSource());

            if (category == null) {
                category = usedLiveAi
                        ? AiService.normalizeCategory(suggestion.getSuggestedCategory())
                        : DEFAULT_CATEGORY;
            }
            if (priority == null) {
                priority = (usedLiveAi && suggestion.getSuggestedPriority() != null)
                        ? suggestion.getSuggestedPriority()
                        : DEFAULT_PRIORITY;
            }
        }

        Ticket ticket = Ticket.builder()
                .title(title)
                .description(description)
                .category(category)
                .priority(priority)
                // Every new ticket always starts as OPEN
                .status(TicketStatus.OPEN)
                .createdBy(creator)
                .assignedTo(null)
                .build();

        return toResponse(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getTickets(String userEmail,
                                           TicketStatus status,
                                           Priority priority,
                                           String category,
                                           String keyword) {
        User currentUser = findUserByEmail(userEmail);

        // Regular USERs are scoped to their own tickets; AGENT/ADMIN search across all tickets
        Long createdById = (currentUser.getRole() == Role.USER) ? currentUser.getId() : null;

        // Convert blank/whitespace strings to null so they are ignored by the WHERE clause
        String normalizedCategory = normalizeBlankToNull(category);
        String normalizedKeyword = normalizeBlankToNull(keyword);

        return ticketRepository.searchTickets(
                        createdById,
                        status,
                        priority,
                        normalizedCategory,
                        normalizedKeyword
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long ticketId, String userEmail) {
        User currentUser = findUserByEmail(userEmail);
        Ticket ticket = findTicketById(ticketId);

        // Regular USERs can only read their own tickets
        if (currentUser.getRole() == Role.USER && !isOwner(ticket, currentUser)) {
            throw new AccessDeniedException("You can only view your own tickets");
        }

        return toResponse(ticket);
    }

    @Transactional
    public TicketResponse updateTicket(Long ticketId, UpdateTicketRequest request, String userEmail) {
        User currentUser = findUserByEmail(userEmail);
        Ticket ticket = findTicketById(ticketId);

        // Only the ticket owner or an ADMIN can edit basic ticket details
        if (currentUser.getRole() != Role.ADMIN && !isOwner(ticket, currentUser)) {
            throw new AccessDeniedException("You can only update your own tickets");
        }

        ticket.setTitle(request.getTitle().trim());
        ticket.setDescription(request.getDescription().trim());
        ticket.setCategory(request.getCategory().trim());
        ticket.setPriority(request.getPriority());

        return toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public TicketResponse updateTicketStatus(Long ticketId, UpdateTicketStatusRequest request) {
        Ticket ticket = findTicketById(ticketId);
        ticket.setStatus(request.getStatus());
        return toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public TicketResponse assignTicket(Long ticketId, AssignTicketRequest request) {
        Ticket ticket = findTicketById(ticketId);
        User assignee = userRepository.findById(request.getAgentId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + request.getAgentId()));

        // Tickets should only be assigned to an AGENT or ADMIN
        if (assignee.getRole() == Role.USER) {
            throw new BadRequestException("Ticket can only be assigned to an AGENT or ADMIN");
        }

        ticket.setAssignedTo(assignee);
        return toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public void deleteTicket(Long ticketId) {
        Ticket ticket = findTicketById(ticketId);
        // Delete child comments first to satisfy the MySQL foreign key constraint
        commentRepository.deleteByTicketId(ticketId);
        ticketRepository.delete(ticket);
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private Ticket findTicketById(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
    }

    private boolean isOwner(Ticket ticket, User user) {
        return ticket.getCreatedBy().getId().equals(user.getId());
    }

    private String normalizeBlankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private TicketResponse toResponse(Ticket ticket) {
        User creator = ticket.getCreatedBy();
        User assignee = ticket.getAssignedTo();

        return TicketResponse.builder()
                .id(ticket.getId())
                .title(ticket.getTitle())
                .description(ticket.getDescription())
                .category(ticket.getCategory())
                .priority(ticket.getPriority())
                .status(ticket.getStatus())
                .createdById(creator.getId())
                .createdByName(creator.getName())
                .createdByEmail(creator.getEmail())
                .assignedToId(assignee != null ? assignee.getId() : null)
                .assignedToName(assignee != null ? assignee.getName() : null)
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }
}
