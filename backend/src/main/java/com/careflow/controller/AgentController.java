package com.careflow.controller;

import com.careflow.security.UserImpl;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/agent")
public class AgentController {
    private final RestClient restClient;

    @Value("${ai-service.base-url:http://localhost:8000}")
    private String aiServiceUrl;

    @Value("${ai-service.integration-token:}")
    private String integrationToken;

    public AgentController(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    @PostConstruct
    public void validateIntegrationToken() {
        if (integrationToken.isBlank()) {
            LoggerFactory.getLogger(AgentController.class).error("AI Service integration token is not configured. Agent chat functionality will be unavailable.");
        }
    }

    @PostMapping("/chat")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'RECEPTIONIST', 'PATIENT')")
    public ResponseEntity<Map<String, Object>> chat(
            @Valid @RequestBody AgentChatRequest request,
            @RequestHeader("Authorization") String userAuthorization,
            Authentication authentication) {
        if (integrationToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Assistant integration is not configured");
        }
        if (!(authentication.getPrincipal() instanceof UserImpl)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A verified user session is required");
        }
        try {
            Map<String, Object> response = restClient.post()
                    .uri(aiServiceUrl + "/api/agent/chat")
                    .header("Authorization", "Bearer " + integrationToken)
                    .header("X-User-Authorization", userAuthorization)
                    .body(Map.of("message", request.message(), "conversation_id", request.conversationId() == null ? "" : request.conversationId()))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return ResponseEntity.ok(response);
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The assistant service could not complete this request");
        }
    }

    public record AgentChatRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 2000)
            String message,
            @jakarta.validation.constraints.Size(max = 100)
            String conversationId) {}
}
