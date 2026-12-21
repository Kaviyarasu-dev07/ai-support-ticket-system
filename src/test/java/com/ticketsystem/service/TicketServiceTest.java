package com.ticketsystem.service;

import com.ticketsystem.dto.AiTriageRequest;
import com.ticketsystem.dto.AiTriageResponse;
import com.ticketsystem.dto.CreateTicketRequest;
import com.ticketsystem.dto.TicketResponse;
import com.ticketsystem.entity.Priority;
import com.ticketsystem.entity.Role;
import com.ticketsystem.entity.Ticket;
import com.ticketsystem.entity.TicketStatus;
import com.ticketsystem.entity.User;
import com.ticketsystem.repository.CommentRepository;
import com.ticketsystem.repository.TicketRepository;
import com.ticketsystem.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for TicketService covering AI triage behavior and USER ownership rules.
 */
@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AiService aiService;

    @InjectMocks
    private TicketService ticketService;

    @Test
    void createTicket_withCategoryAndPriority_usesClientValuesAndSkipsAi() {
        // Arrange
        User user = buildUser(1L, "user@example.com", Role.USER);
        CreateTicketRequest request = new CreateTicketRequest(
                "Invoice mismatch",
                "Wrong GST amount shown on invoice.",
                "BILLING",
                Priority.LOW
        );

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(10L);
            return t;
        });

        // Act
        TicketResponse response = ticketService.createTicket(request, user.getEmail());

        // Assert: AI was never called because both values were provided
        verify(aiService, never()).triageTicket(any(AiTriageRequest.class));
        assertEquals("BILLING", response.getCategory());
        assertEquals(Priority.LOW, response.getPriority());
        assertEquals(TicketStatus.OPEN, response.getStatus());
    }

    @Test
    void createTicket_withoutCategoryAndPriority_usesAiSuggestions() {
        // Arrange
        User user = buildUser(1L, "user@example.com", Role.USER);
        CreateTicketRequest request = new CreateTicketRequest(
                "Money deducted twice",
                "My card was charged twice during checkout.",
                null,
                null
        );

        AiTriageResponse aiSuggestion = AiTriageResponse.builder()
                .suggestedCategory("Billing") // mixed case to verify normalization
                .suggestedPriority(Priority.HIGH)
                .source("AI")
                .build();

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(aiService.triageTicket(any(AiTriageRequest.class))).thenReturn(aiSuggestion);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(11L);
            return t;
        });

        // Act
        TicketResponse response = ticketService.createTicket(request, user.getEmail());

        // Assert: AI was called and output normalized to uppercase
        verify(aiService).triageTicket(any(AiTriageRequest.class));
        assertEquals("BILLING", response.getCategory());
        assertEquals(Priority.HIGH, response.getPriority());
    }

    @Test
    void createTicket_whenAiFallsBack_usesGeneralAndMedium() {
        // Arrange
        User user = buildUser(1L, "user@example.com", Role.USER);
        CreateTicketRequest request = new CreateTicketRequest(
                "App issue",
                "Something went wrong on my dashboard.",
                null,
                null
        );

        AiTriageResponse fallbackResponse = AiTriageResponse.builder()
                .suggestedCategory("TECHNICAL")
                .suggestedPriority(Priority.HIGH)
                .source("FALLBACK") // Gemini failed / unconfigured
                .build();

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(aiService.triageTicket(any(AiTriageRequest.class))).thenReturn(fallbackResponse);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(12L);
            return t;
        });

        // Act
        TicketResponse response = ticketService.createTicket(request, user.getEmail());

        // Assert: ticket is still saved with safe defaults GENERAL / MEDIUM
        assertEquals("GENERAL", response.getCategory());
        assertEquals(Priority.MEDIUM, response.getPriority());
    }

    @Test
    void getTicketById_whenUserAccessesAnotherUsersTicket_throwsAccessDeniedException() {
        // Arrange
        User owner = buildUser(1L, "owner@example.com", Role.USER);
        User otherUser = buildUser(2L, "other@example.com", Role.USER);
        Ticket ticket = Ticket.builder()
                .id(50L)
                .title("Private ticket")
                .description("Only owner should see this.")
                .category("ACCOUNT")
                .priority(Priority.MEDIUM)
                .status(TicketStatus.OPEN)
                .createdBy(owner)
                .build();

        when(userRepository.findByEmail(otherUser.getEmail())).thenReturn(Optional.of(otherUser));
        when(ticketRepository.findById(50L)).thenReturn(Optional.of(ticket));

        // Act & Assert
        assertThrows(AccessDeniedException.class,
                () -> ticketService.getTicketById(50L, otherUser.getEmail()));
    }

    @Test
    void getTickets_forRegularUser_filtersByCurrentUserId() {
        // Arrange
        User user = buildUser(7L, "user@example.com", Role.USER);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(ticketRepository.searchTickets(7L, null, null, null, "refund"))
                .thenReturn(List.of());

        // Act
        ticketService.getTickets(user.getEmail(), null, null, null, "refund");

        // Assert: USER can only query their own tickets (createdById = 7L, never null)
        verify(ticketRepository).searchTickets(7L, null, null, null, "refund");
    }

    private User buildUser(Long id, String email, Role role) {
        return User.builder()
                .id(id)
                .name("Test User " + id)
                .email(email)
                .password("hashed")
                .role(role)
                .build();
    }
}
