package com.EnglishApp.auth_service.controller;

import com.EnglishApp.auth_service.common.DataUtil;
import com.EnglishApp.auth_service.domain.dto.ApiResponse;
import com.EnglishApp.auth_service.domain.dto.AuthResponse;
import com.EnglishApp.auth_service.domain.dto.LoginRequest;
import com.EnglishApp.auth_service.domain.dto.RegisterRequest;
import com.EnglishApp.auth_service.domain.dto.RegisterResponse;
import com.EnglishApp.auth_service.domain.dto.RefreshTokenRequest;
import com.EnglishApp.auth_service.domain.dto.ResendOtpRequest;
import com.EnglishApp.auth_service.domain.dto.VerifyEmailRequest;
import com.EnglishApp.auth_service.service.AuthService;
import com.EnglishApp.auth_service.service.LoginAttemptService;
import com.EnglishApp.auth_service.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final AuthService authService;
    private final LoginAttemptService loginAttemptService;
    private final TokenService tokenService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success("Register successfully. Please verify email.", authService.register(request));
    }

    @PostMapping("/register/web-admin")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RegisterResponse> registerWebAdmin(@Valid @RequestBody RegisterRequest request, @RequestHeader(name = "X-Admin-Invite-Code", required = false) String inviteCode) {
        return ApiResponse.success("Register successfully. Please verify email.", authService.registerWebAdmin(request, inviteCode));
    }

    @PostMapping("/verify-email")
    public ApiResponse<AuthResponse> verifyEmail(@Valid @RequestBody VerifyEmailRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.success("Email verified successfully", authService.verifyEmail(request, httpRequest));
    }

    @PostMapping("/resend-otp")
    public ApiResponse<RegisterResponse> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        return ApiResponse.success("OTP resent successfully", authService.resendOtp(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String username = authService.resolveUsernameOrEmail(request.username());
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.password())
            );
            authService.ensureEmailVerified(username);
            loginAttemptService.loginSucceeded(username);
            log.info("login_success username={} ip={}", username, clientIp(httpRequest));
            return ApiResponse.success("Login successfully", tokenService.createToken(authentication, httpRequest));
        } catch (BadCredentialsException ex) {
            loginAttemptService.loginFailed(username);
            log.warn("login_failed username={} ip={} reason=bad_credentials", username, clientIp(httpRequest));
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        } catch (LockedException ex) {
            log.warn("login_blocked username={} ip={}", username, clientIp(httpRequest));
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Exceeded login attempt limit");
        } catch (DisabledException ex) {
            log.warn("login_disabled username={} ip={}", username, clientIp(httpRequest));
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not active");
        }
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.success("Token refreshed successfully", tokenService.refresh(request.refreshToken(), httpRequest));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        tokenService.revoke(request.refreshToken());
        return ApiResponse.success("Logout successfully", null);
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (DataUtil.hasText(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
