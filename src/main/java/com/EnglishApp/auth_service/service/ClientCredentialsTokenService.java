package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.dto.OAuthTokenResponse;

public interface ClientCredentialsTokenService {
    OAuthTokenResponse issueToken(String clientId, String clientSecret, String requestedScope);
}
