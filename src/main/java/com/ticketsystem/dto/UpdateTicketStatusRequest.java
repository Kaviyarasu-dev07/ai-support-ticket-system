package com.ticketsystem.dto;

import com.ticketsystem.entity.TicketStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request body for updating a ticket's status (AGENT / ADMIN only).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTicketStatusRequest {

    @NotNull(message = "Status is required (OPEN, IN_PROGRESS, RESOLVED, or CLOSED)")
    private TicketStatus status;
}
