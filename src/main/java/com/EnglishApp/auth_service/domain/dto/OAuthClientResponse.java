package com.EnglishApp.auth_service.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class OAuthClientResponse {
    private final String clientId;
    private final String clientName;
    private final String scopes;
    private final Byte status;
}
