package com.example.main.auth.dto;

import com.example.main.auth.enums.AuthProvider;
import com.example.main.auth.enums.RoleType;
import com.example.main.auth.enums.UserLevel;
import com.example.main.auth.enums.UserStatus;

import java.sql.Timestamp;
import java.util.Set;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        boolean verified,
        UserLevel level,
        AuthProvider authProvider,
        UserStatus status,
        Set<RoleType> roles,
        Timestamp createdAt
) {
}