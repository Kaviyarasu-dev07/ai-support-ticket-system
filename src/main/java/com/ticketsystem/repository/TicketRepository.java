package com.ticketsystem.repository;

import com.ticketsystem.entity.Priority;
import com.ticketsystem.entity.Ticket;
import com.ticketsystem.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Provides built-in CRUD and filter queries for the Ticket entity.
 */
@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // All tickets raised by a specific user
    List<Ticket> findByCreatedByIdOrderByCreatedAtDesc(Long userId);

    // Filter queries for agents and admins
    List<Ticket> findAllByOrderByCreatedAtDesc();

    List<Ticket> findByStatusOrderByCreatedAtDesc(TicketStatus status);

    List<Ticket> findByPriorityOrderByCreatedAtDesc(Priority priority);

    List<Ticket> findByStatusAndPriorityOrderByCreatedAtDesc(TicketStatus status, Priority priority);

    // Count queries for Admin dashboard statistics (fast SQL COUNT queries)
    long countByStatus(TicketStatus status);

    long countByPriority(Priority priority);

    long countByAssignedToIsNull();
}
