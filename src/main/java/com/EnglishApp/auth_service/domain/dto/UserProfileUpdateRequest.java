package com.EnglishApp.auth_service.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserProfileUpdateRequest(
        @NotBlank @Size(max = 128) String displayName,
        @Size(max = 32) String phone,
        @Size(max = 255) String bio,
        @Size(max = 512) String avatarUrl
) {
}
