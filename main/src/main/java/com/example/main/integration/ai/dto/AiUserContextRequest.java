package com.example.main.integration.ai.dto;

import java.util.Set;
import java.util.UUID;

public record AiUserContextRequest(
        UUID userId,
        String email,
        String fullName,
        String level,
        boolean verified,
        Set<String> roles
) {
}