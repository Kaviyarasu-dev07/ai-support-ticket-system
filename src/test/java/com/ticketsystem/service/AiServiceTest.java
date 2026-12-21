package com.ticketsystem.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketsystem.dto.AiTriageRequest;
import com.ticketsystem.dto.AiTriageResponse;
import com.ticketsystem.repository.CommentRepository;
import com.ticketsystem.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for AiService fallback behavior and category normalization.
 */
@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock
    private RestClient aiRestClient;

    @Mock
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private RestClient.RequestBodySpec requestBodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private CommentRepository commentRepository;

    private AiService aiService;

    @BeforeEach
    void setUp() {
        aiService = new AiService(aiRestClient, new ObjectMapper(), ticketRepository, commentRepository);
        ReflectionTestUtils.setField(aiService, "baseUrl", "https://generativelanguage.googleapis.com/v1beta");
        ReflectionTestUtils.setField(aiService, "model", "gemini-3.5-flash-lite");
    }

    @Test
    void triageTicket_whenGeminiReturnsHttpError_returnsFallbackWithoutThrowing() {
        // Arrange
        ReflectionTestUtils.setField(aiService, "apiKey", "fake-test-key");
        AiTriageRequest request = new AiTriageRequest(
                "Payment deducted twice",
                "My card was charged twice during checkout."
        );

        when(aiRestClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(eq("x-goog-api-key"), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(MediaType.APPLICATION_JSON)).thenReturn(requestBodySpec);
        when(requestBodySpec.body(anyMap())).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(String.class))
                .thenThrow(new HttpServerErrorException(HttpStatus.SERVICE_UNAVAILABLE));

        // Act
        AiTriageResponse response = aiService.triageTicket(request);

        // Assert: does not crash, falls back cleanly
        assertEquals("FALLBACK", response.getSource());
        assertEquals("BILLING", response.getSuggestedCategory());
    }

    @Test
    void triageTicket_whenApiKeyIsMissing_returnsFallback() {
        // Arrange
        ReflectionTestUtils.setField(aiService, "apiKey", "");
        AiTriageRequest request = new AiTriageRequest("General question", "How do I update my profile?");

        // Act
        AiTriageResponse response = aiService.triageTicket(request);

        // Assert
        assertEquals("FALLBACK", response.getSource());
    }

    @Test
    void normalizeCategory_uppercasesAllowedValuesAndDefaultsUnknownToGeneral() {
        assertEquals("BILLING", AiService.normalizeCategory("Billing"));
        assertEquals("TECHNICAL", AiService.normalizeCategory("  technical "));
        assertEquals("GENERAL", AiService.normalizeCategory("Network"));
        assertEquals("GENERAL", AiService.normalizeCategory(""));
    }
}
