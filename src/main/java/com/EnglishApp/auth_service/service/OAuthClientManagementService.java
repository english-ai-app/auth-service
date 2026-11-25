package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.dto.CreateOAuthClientRequest;
import com.EnglishApp.auth_service.domain.dto.OAuthClientResponse;
import com.EnglishApp.auth_service.domain.dto.UpdateOAuthClientScopesRequest;
import java.util.List;

public interface OAuthClientManagementService {
    OAuthClientResponse createClient(CreateOAuthClientRequest request);
    List<OAuthClientResponse> getClients();
    OAuthClientResponse updateScopes(String clientId, UpdateOAuthClientScopesRequest request);
}
