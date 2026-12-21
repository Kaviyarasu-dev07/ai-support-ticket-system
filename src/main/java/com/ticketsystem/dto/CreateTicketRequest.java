package com.ticketsystem.dto;

import com.ticketsystem.entity.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request body for creating a new support ticket.
 * Status is intentionally excluded — every new ticket always starts as OPEN.
 * Category and priority are optional: if either is omitted, the AI suggestion
 * service fills it in (falling back to GENERAL / MEDIUM if AI is unavailable).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateTicketRequest {

    @NotBlank(message = "Title is required")
    @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(min = 5, max = 5000, message = "Description must be between 5 and 5000 characters")
    private String description;

    // Optional — auto-filled by AI (or GENERAL) when missing or blank
    @Size(max = 50, message = "Category must be at most 50 characters")
    private String category;

    // Optional — auto-filled by AI (or MEDIUM) when missing
    private Priority priority;
}
