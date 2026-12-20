package com.ticketsystem.dto;

import com.ticketsystem.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Safe representation of a ticket comment returned by REST APIs.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentResponse {

    private Long id;
    private Long ticketId;
    private Long userId;
    private String userName;
    private Role userRole;
    private String message;
    private LocalDateTime createdAt;
}
