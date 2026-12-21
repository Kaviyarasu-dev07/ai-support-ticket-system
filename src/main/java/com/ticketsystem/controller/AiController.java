package com.ticketsystem.controller;

import com.ticketsystem.dto.AiReplyResponse;
import com.ticketsystem.dto.AiTriageRequest;
import com.ticketsystem.dto.AiTriageResponse;
import com.ticketsystem.service.AiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for AI-assisted ticket triage and agent reply drafting.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    // Any authenticated user can ask AI to suggest category & priority before submitting a ticket
    @PostMapping("/ai/triage")
    public ResponseEntity<AiTriageResponse> triageTicket(@Valid @RequestBody AiTriageRequest request) {
        return ResponseEntity.ok(aiService.triageTicket(request));
    }

    // Only AGENT or ADMIN can generate a draft reply for a ticket (human reviews before posting)
    @PostMapping("/tickets/{ticketId}/ai-reply")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    public ResponseEntity<AiReplyResponse> suggestReply(@PathVariable Long ticketId) {
        return ResponseEntity.ok(aiService.suggestReply(ticketId));
    }
}
