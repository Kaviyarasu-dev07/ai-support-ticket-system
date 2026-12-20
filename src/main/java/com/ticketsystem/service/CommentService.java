package com.ticketsystem.service;

import com.ticketsystem.dto.CommentResponse;
import com.ticketsystem.dto.CreateCommentRequest;
import com.ticketsystem.entity.Comment;
import com.ticketsystem.entity.Role;
import com.ticketsystem.entity.Ticket;
import com.ticketsystem.entity.User;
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
 * Business logic for adding, reading, and deleting comments on support tickets.
 */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    @Transactional
    public CommentResponse addComment(Long ticketId, CreateCommentRequest request, String userEmail) {
        User currentUser = findUserByEmail(userEmail);
        Ticket ticket = findTicketById(ticketId);

        // Regular USERs can only comment on their own tickets; AGENT/ADMIN can comment on any ticket
        ensureCanAccessTicket(ticket, currentUser, "You can only comment on your own tickets");

        Comment comment = Comment.builder()
                .ticket(ticket)
                .user(currentUser)
                .message(request.getMessage().trim())
                .build();

        return toResponse(commentRepository.save(comment));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsByTicket(Long ticketId, String userEmail) {
        User currentUser = findUserByEmail(userEmail);
        Ticket ticket = findTicketById(ticketId);

        ensureCanAccessTicket(ticket, currentUser, "You can only view comments on your own tickets");

        return commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void deleteComment(Long ticketId, Long commentId, String userEmail) {
        User currentUser = findUserByEmail(userEmail);

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found with id: " + commentId));

        // Make sure the comment actually belongs to the ticket in the URL
        if (!comment.getTicket().getId().equals(ticketId)) {
            throw new ResourceNotFoundException("Comment " + commentId + " not found on ticket " + ticketId);
        }

        boolean isAuthor = comment.getUser().getId().equals(currentUser.getId());
        if (currentUser.getRole() != Role.ADMIN && !isAuthor) {
            throw new AccessDeniedException("You can only delete your own comments");
        }

        commentRepository.delete(comment);
    }

    private void ensureCanAccessTicket(Ticket ticket, User user, String errorMessage) {
        boolean isOwner = ticket.getCreatedBy().getId().equals(user.getId());
        if (user.getRole() == Role.USER && !isOwner) {
            throw new AccessDeniedException(errorMessage);
        }
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private Ticket findTicketById(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
    }

    private CommentResponse toResponse(Comment comment) {
        User author = comment.getUser();
        return CommentResponse.builder()
                .id(comment.getId())
                .ticketId(comment.getTicket().getId())
                .userId(author.getId())
                .userName(author.getName())
                .userRole(author.getRole())
                .message(comment.getMessage())
                .createdAt(comment.getCreatedAt())
                .build();
    }
}
