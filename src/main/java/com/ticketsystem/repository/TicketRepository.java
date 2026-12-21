package com.ticketsystem.repository;

import com.ticketsystem.entity.Priority;
import com.ticketsystem.entity.Ticket;
import com.ticketsystem.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Provides built-in CRUD and filter queries for the Ticket entity.
 */
@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // All tickets raised by a specific user
    List<Ticket> findByCreatedByIdOrderByCreatedAtDesc(Long userId);

    // Flexible search & filter query (any combination of optional parameters)
    @Query("""
            SELECT t FROM Ticket t
            WHERE (:createdById IS NULL OR t.createdBy.id = :createdById)
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:category IS NULL OR LOWER(t.category) = LOWER(:category))
              AND (
                  :keyword IS NULL
                  OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY t.createdAt DESC
            """)
    List<Ticket> searchTickets(
            @Param("createdById") Long createdById,
            @Param("status") TicketStatus status,
            @Param("priority") Priority priority,
            @Param("category") String category,
            @Param("keyword") String keyword
    );

    // Count queries for Admin dashboard statistics (fast SQL COUNT queries)
    long countByStatus(TicketStatus status);

    long countByPriority(Priority priority);

    long countByAssignedToIsNull();
}
