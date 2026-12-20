package com.ticketsystem.repository;

import com.ticketsystem.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Provides built-in CRUD and ticket-thread queries for the Comment entity.
 */
@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Fetch comments oldest-first so they read like a conversation thread
    List<Comment> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    // Removes all comments belonging to a ticket (used before deleting the ticket)
    void deleteByTicketId(Long ticketId);
}
