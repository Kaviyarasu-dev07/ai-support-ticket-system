package com.ticketsystem.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Summary statistics returned for the Admin dashboard.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsResponse {

    // Ticket metrics
    private long totalTickets;
    private long openTickets;
    private long inProgressTickets;
    private long resolvedTickets;
    private long closedTickets;
    private long unassignedTickets;
    private long lowPriorityTickets;
    private long mediumPriorityTickets;
    private long highPriorityTickets;

    // User metrics
    private long totalUsers;
    private long totalAgents;
    private long totalAdmins;
}
