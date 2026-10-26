package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.dto.CreateOAuthClientRequest;
import com.EnglishApp.auth_service.domain.dto.OAuthClientResponse;

public interface OAuthClientManagementService {
    OAuthClientResponse createClient(CreateOAuthClientRequest request);
}
