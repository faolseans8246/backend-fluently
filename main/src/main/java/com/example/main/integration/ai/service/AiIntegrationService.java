package com.example.main.integration.ai.service;

import com.example.main.auth.entity.User;
import com.example.main.auth.security.AuthenticatedUser;
import com.example.main.integration.ai.dto.AiUserContextRequest;
import com.example.main.payloads.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AiIntegrationService {

    private final RestClient.Builder restClientBuilder;

    @Value("${app.ai.base-url}")
    private String aiBaseUrl;

    @Value("${app.ai.service-key}")
    private String aiServiceKey;

    public ApiResponse syncUserContext(AuthenticatedUser authenticatedUser) {
        User user = authenticatedUser.getUser();
        AiUserContextRequest request = new AiUserContextRequest(
                user.getId(),
                user.getEmail(),
                user.getFirstName() + " " + user.getLastName(),
                user.getLevel().name(),
                user.isVerified(),
                user.getRoles().stream().map(Enum::name).collect(java.util.stream.Collectors.toSet())
        );

        Map<?, ?> response = restClientBuilder.build()
                .post()
                .uri(aiBaseUrl + "/api/v1/ai/context/sync")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .header("X-Service-Key", aiServiceKey)
                .body(request)
                .retrieve()
                .body(Map.class);

        return ApiResponse.success("AI service bilan foydalanuvchi konteksti sinxron qilindi", response);
    }
}