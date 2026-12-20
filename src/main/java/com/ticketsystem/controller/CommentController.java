package com.ticketsystem.controller;

import com.ticketsystem.dto.CommentResponse;
import com.ticketsystem.dto.CreateCommentRequest;
import com.ticketsystem.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Nested REST endpoints for comments inside a support ticket.
 * Base URL: /api/tickets/{ticketId}/comments
 */
@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    // Add a reply to a ticket (ticket owner, AGENT, or ADMIN)
    @PostMapping
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable Long ticketId,
            @Valid @RequestBody CreateCommentRequest request,
            Authentication authentication) {
        CommentResponse response = commentService.addComment(ticketId, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Read all comments on a ticket, oldest first (ticket owner, AGENT, or ADMIN)
    @GetMapping
    public ResponseEntity<List<CommentResponse>> getComments(
            @PathVariable Long ticketId,
            Authentication authentication) {
        return ResponseEntity.ok(commentService.getCommentsByTicket(ticketId, authentication.getName()));
    }

    // Delete a comment (comment author or ADMIN)
    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long ticketId,
            @PathVariable Long commentId,
            Authentication authentication) {
        commentService.deleteComment(ticketId, commentId, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
