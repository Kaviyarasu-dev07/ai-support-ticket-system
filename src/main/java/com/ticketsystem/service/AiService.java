package com.ticketsystem.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketsystem.dto.AiReplyResponse;
import com.ticketsystem.dto.AiTriageRequest;
import com.ticketsystem.dto.AiTriageResponse;
import com.ticketsystem.entity.Comment;
import com.ticketsystem.entity.Priority;
import com.ticketsystem.entity.Ticket;
import com.ticketsystem.exception.ResourceNotFoundException;
import com.ticketsystem.repository.CommentRepository;
import com.ticketsystem.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Integrates with the official Google Gemini REST API (generateContent) for:
 * 1) Ticket triage (auto-suggesting category and priority)
 * 2) Drafting polite reply suggestions for agents (human-in-the-loop)
 *
 * Uses the x-goog-api-key header (never puts the API key in the URL or logs).
 * If GEMINI_API_KEY is missing or the call fails, it gracefully falls back
 * so the app keeps working reliably.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiService {

    public static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "GENERAL", "BILLING", "TECHNICAL", "ACCOUNT", "OTHER"
    );

    private final RestClient aiRestClient;
    private final ObjectMapper objectMapper;
    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;

    @Value("${gemini.api-key:}")
    private String apiKey;

    @Value("${gemini.base-url}")
    private String baseUrl;

    @Value("${gemini.model}")
    private String model;

    /**
     * Suggests a category and priority for a ticket based on its title and description.
     */
    public AiTriageResponse triageTicket(AiTriageRequest request) {
        if (!isAiConfigured()) {
            log.warn("Gemini triage skipped: GEMINI_API_KEY is not set");
            return fallbackTriage(request, "GEMINI_API_KEY not configured; used fallback defaults");
        }

        String systemPrompt = """
                You are a support ticket triage assistant.
                Reply with ONLY valid JSON (no markdown, no extra text) using this exact structure:
                {"category":"<EXACTLY ONE OF: GENERAL, BILLING, TECHNICAL, ACCOUNT, OTHER>","priority":"<EXACTLY ONE OF: LOW, MEDIUM, HIGH>","reason":"<one short sentence>"}
                """;

        String userPrompt = "Title: " + request.getTitle() + "\nDescription: " + request.getDescription();

        try {
            String rawContent = callGemini(systemPrompt, userPrompt);
            String cleanedJson = stripCodeFences(rawContent);
            JsonNode node = objectMapper.readTree(cleanedJson);

            String category = normalizeCategory(node.path("category").asText(""));
            Priority priority = parsePrioritySafely(node.path("priority").asText(""));
            String reason = node.path("reason").asText("Suggested by Gemini triage").trim();

            return AiTriageResponse.builder()
                    .suggestedCategory(category)
                    .suggestedPriority(priority)
                    .reason(reason)
                    .source("AI")
                    .build();
        } catch (Exception ex) {
            logGeminiFailure("triage", ex);
            return fallbackTriage(request, "Gemini service unavailable; used fallback defaults");
        }
    }

    /**
     * Drafts a helpful reply for an agent based on the ticket details and comment history.
     * The draft is NOT saved automatically — an agent reviews and posts it via the Comments API.
     */
    @Transactional(readOnly = true)
    public AiReplyResponse suggestReply(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));

        List<Comment> comments = commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);

        if (!isAiConfigured()) {
            log.warn("Gemini reply draft skipped for ticket {}: GEMINI_API_KEY is not set", ticketId);
            return fallbackReply(ticket);
        }

        StringBuilder conversation = new StringBuilder();
        conversation.append("Ticket Title: ").append(ticket.getTitle()).append("\n");
        conversation.append("Category: ").append(ticket.getCategory()).append("\n");
        conversation.append("Priority: ").append(ticket.getPriority()).append("\n");
        conversation.append("Status: ").append(ticket.getStatus()).append("\n");
        conversation.append("Description: ").append(ticket.getDescription()).append("\n");

        if (!comments.isEmpty()) {
            conversation.append("\nRecent Comments:\n");
            for (Comment c : comments) {
                conversation.append("- ").append(c.getUser().getRole())
                        .append(": ").append(c.getMessage()).append("\n");
            }
        }

        String systemPrompt = """
                You are a polite, concise customer support agent.
                Write a short, helpful draft reply (3-5 sentences) addressing the user's issue and next steps.
                Do not invent fake refund IDs, URLs, or passwords.
                """;

        try {
            String draft = callGemini(systemPrompt, conversation.toString()).trim();
            return AiReplyResponse.builder()
                    .ticketId(ticket.getId())
                    .suggestedReply(draft)
                    .source("AI")
                    .build();
        } catch (Exception ex) {
            logGeminiFailure("reply draft", ex);
            return fallbackReply(ticket);
        }
    }

    // Calls Google Gemini REST endpoint: POST {baseUrl}/models/{model}:generateContent
    private String callGemini(String systemPrompt, String userPrompt) throws Exception {
        String endpoint = baseUrl.replaceAll("/+$", "") + "/models/" + model.trim() + ":generateContent";

        Map<String, Object> requestBody = Map.of(
                "system_instruction", Map.of(
                        "parts", List.of(Map.of("text", systemPrompt))
                ),
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", userPrompt))
                        )
                ),
                "generationConfig", Map.of(
                        "temperature", 0.2
                )
        );

        String responseJson = aiRestClient.post()
                .uri(endpoint)
                .header("x-goog-api-key", apiKey.trim())
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);

        JsonNode root = objectMapper.readTree(responseJson);
        String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (text.isBlank()) {
            throw new IllegalStateException("Empty response from Gemini");
        }
        return text;
    }

    // Logs exactly ONE clean WARN line with exception type and HTTP status (never API key or full URL)
    private void logGeminiFailure(String operation, Exception ex) {
        String status = (ex instanceof RestClientResponseException httpEx)
                ? String.valueOf(httpEx.getStatusCode().value())
                : "N/A";
        log.warn("Gemini {} failed: type={}, status={}", operation, ex.getClass().getSimpleName(), status);
    }

    private boolean isAiConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Converts an AI-returned category to uppercase and allows only ALLOWED_CATEGORIES.
     * Returns GENERAL if blank or not in the allowed list.
     */
    public static String normalizeCategory(String value) {
        if (value == null || value.isBlank()) {
            log.warn("Gemini triage returned blank category; defaulting to GENERAL");
            return "GENERAL";
        }
        String upper = value.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_CATEGORIES.contains(upper)) {
            log.warn("Gemini triage returned unsupported category; defaulting to GENERAL");
            return "GENERAL";
        }
        return upper;
    }

    private Priority parsePrioritySafely(String value) {
        if (value == null || value.isBlank()) {
            log.warn("Gemini triage returned blank priority; defaulting to MEDIUM");
            return Priority.MEDIUM;
        }
        String upper = value.trim().toUpperCase(Locale.ROOT);
        try {
            return Priority.valueOf(upper);
        } catch (IllegalArgumentException ex) {
            log.warn("Gemini triage returned invalid priority; defaulting to MEDIUM");
            return Priority.MEDIUM;
        }
    }

    // Removes accidental ```json ... ``` wrappers returned by some LLMs
    private String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline != -1 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    // Simple keyword-based fallback when AI is unconfigured or unavailable
    private AiTriageResponse fallbackTriage(AiTriageRequest request, String reason) {
        String text = (request.getTitle() + " " + request.getDescription()).toLowerCase();

        String category = "GENERAL";
        if (containsAny(text, "login", "password", "otp", "auth", "token", "signin", "account")) {
            category = "ACCOUNT";
        } else if (containsAny(text, "payment", "refund", "invoice", "billing", "charge", "card", "deducted")) {
            category = "BILLING";
        } else if (containsAny(text, "crash", "error", "bug", "500", "exception", "broken", "slow", "timeout", "network", "down", "outage")) {
            category = "TECHNICAL";
        }

        Priority priority = Priority.MEDIUM;
        if (containsAny(text, "urgent", "down", "outage", "critical", "payment failed", "500", "locked out")) {
            priority = Priority.HIGH;
        } else if (containsAny(text, "suggestion", "feature", "typo", "question", "minor")) {
            priority = Priority.LOW;
        }

        return AiTriageResponse.builder()
                .suggestedCategory(category)
                .suggestedPriority(priority)
                .reason(reason)
                .source("FALLBACK")
                .build();
    }

    private AiReplyResponse fallbackReply(Ticket ticket) {
        String draft = "Hi " + ticket.getCreatedBy().getName()
                + ", thank you for contacting support regarding \"" + ticket.getTitle()
                + "\". Our team is reviewing your " + ticket.getCategory().toLowerCase()
                + " issue (priority: " + ticket.getPriority()
                + ") and will update you shortly with next steps.";

        return AiReplyResponse.builder()
                .ticketId(ticket.getId())
                .suggestedReply(draft)
                .source("FALLBACK")
                .build();
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
