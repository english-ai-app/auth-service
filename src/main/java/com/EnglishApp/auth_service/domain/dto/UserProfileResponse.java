package com.EnglishApp.auth_service.domain.dto;

import java.time.LocalDateTime;

public record UserProfileResponse(
        Long id,
        String email,
        String phone,
        String username,
        String displayName,
        String avatarUrl,
        String bio,
        LocalDateTime createdAt
) {
}
