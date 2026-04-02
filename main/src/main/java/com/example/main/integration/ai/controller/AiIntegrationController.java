package com.example.main.integration.ai.controller;

import com.example.main.auth.security.AuthenticatedUser;
import com.example.main.integration.ai.service.AiIntegrationService;
import com.example.main.payloads.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ai")
public class AiIntegrationController {

    private final AiIntegrationService aiIntegrationService;

    @PostMapping("/context/sync")
    public ResponseEntity<ApiResponse> syncContext(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return ResponseEntity.ok(aiIntegrationService.syncUserContext(authenticatedUser));
    }
}