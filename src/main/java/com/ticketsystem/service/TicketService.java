package com.ticketsystem.service;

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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for creating, viewing, filtering, updating, assigning, and deleting tickets.
 */
@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request, String userEmail) {
        User creator = findUserByEmail(userEmail);

        Ticket ticket = Ticket.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .category(request.getCategory().trim())
                .priority(request.getPriority())
                // Every new ticket always starts as OPEN
                .status(TicketStatus.OPEN)
                .createdBy(creator)
                .assignedTo(null)
                .build();

        return toResponse(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getTickets(String userEmail, TicketStatus status, Priority priority) {
        User currentUser = findUserByEmail(userEmail);

        // Regular USERs can only view tickets they created
        if (currentUser.getRole() == Role.USER) {
            return ticketRepository.findByCreatedByIdOrderByCreatedAtDesc(currentUser.getId())
                    .stream()
                    .filter(ticket -> status == null || ticket.getStatus() == status)
                    .filter(ticket -> priority == null || ticket.getPriority() == priority)
                    .map(this::toResponse)
                    .toList();
        }

        // AGENT and ADMIN can view all tickets with optional filters
        List<Ticket> tickets;
        if (status != null && priority != null) {
            tickets = ticketRepository.findByStatusAndPriorityOrderByCreatedAtDesc(status, priority);
        } else if (status != null) {
            tickets = ticketRepository.findByStatusOrderByCreatedAtDesc(status);
        } else if (priority != null) {
            tickets = ticketRepository.findByPriorityOrderByCreatedAtDesc(priority);
        } else {
            tickets = ticketRepository.findAllByOrderByCreatedAtDesc();
        }

        return tickets.stream().map(this::toResponse).toList();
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
