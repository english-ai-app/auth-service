package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.dto.AdminUserPageResponse;
import com.EnglishApp.auth_service.domain.dto.AuthResponse;
import com.EnglishApp.auth_service.domain.dto.RegisterRequest;
import com.EnglishApp.auth_service.domain.dto.RegisterResponse;
import com.EnglishApp.auth_service.domain.dto.ResendOtpRequest;
import com.EnglishApp.auth_service.domain.dto.VerifyEmailRequest;

import jakarta.servlet.http.HttpServletRequest;

public interface AuthService {
    RegisterResponse register(RegisterRequest request);

    RegisterResponse registerWebAdmin(RegisterRequest request, String inviteCode);

    RegisterResponse registerAdminFromDashboard(RegisterRequest request);

    AdminUserPageResponse getUsersForAdmin(int page, int size, String keyword);

    AuthResponse verifyEmail(VerifyEmailRequest request, HttpServletRequest httpRequest);

    RegisterResponse resendOtp(ResendOtpRequest request);

    void ensureEmailVerified(String usernameOrEmail);

    String resolveUsernameOrEmail(String usernameOrEmail);
}
