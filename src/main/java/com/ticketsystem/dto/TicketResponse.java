package com.ticketsystem.dto;

import com.ticketsystem.entity.Priority;
import com.ticketsystem.entity.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Flat, safe representation of a ticket returned by REST APIs.
 * Avoids returning JPA entities directly (no lazy-proxy issues or password leaks).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketResponse {

    private Long id;
    private String title;
    private String description;
    private String category;
    private Priority priority;
    private TicketStatus status;

    private Long createdById;
    private String createdByName;
    private String createdByEmail;

    // Nullable until an agent is assigned
    private Long assignedToId;
    private String assignedToName;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
