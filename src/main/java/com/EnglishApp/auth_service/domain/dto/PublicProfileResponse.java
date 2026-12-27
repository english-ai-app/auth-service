package com.EnglishApp.auth_service.domain.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PublicProfileResponse {
    private Long userId;
    private String displayName;
    private String avatarUrl;
}
