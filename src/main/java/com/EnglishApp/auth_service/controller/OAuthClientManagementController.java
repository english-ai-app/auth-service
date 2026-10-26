package com.EnglishApp.auth_service.controller;

import com.EnglishApp.auth_service.domain.dto.ApiResponse;
import com.EnglishApp.auth_service.domain.dto.CreateOAuthClientRequest;
import com.EnglishApp.auth_service.domain.dto.OAuthClientResponse;
import com.EnglishApp.auth_service.service.OAuthClientManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/oauth-clients")
@RequiredArgsConstructor
public class OAuthClientManagementController {
    private final OAuthClientManagementService oauthClientManagementService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OAuthClientResponse> createClient(@Valid @RequestBody CreateOAuthClientRequest request) {
        return ApiResponse.success(
                "OAuth client created successfully",
                oauthClientManagementService.createClient(request)
        );
    }
}
