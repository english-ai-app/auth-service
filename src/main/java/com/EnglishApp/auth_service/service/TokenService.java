package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.dto.AuthResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.core.Authentication;

import java.util.List;

public interface TokenService {
    AuthResponse createToken(Authentication authentication, HttpServletRequest request);

    AuthResponse createTokenForUser(
            String username, List<String> roles, HttpServletRequest request);

    AuthResponse refresh(String rawRefreshToken, HttpServletRequest request);

    void revoke(String rawRefreshToken);
}
