package com.EnglishApp.auth_service.service.impl;

import com.EnglishApp.auth_service.common.DataUtil;
import com.EnglishApp.auth_service.common.DateUtils;
import com.EnglishApp.auth_service.domain.dto.AdminUserPageResponse;
import com.EnglishApp.auth_service.domain.dto.AdminUserResponse;
import com.EnglishApp.auth_service.domain.dto.AuthResponse;
import com.EnglishApp.auth_service.domain.dto.RegisterRequest;
import com.EnglishApp.auth_service.domain.dto.RegisterResponse;
import com.EnglishApp.auth_service.domain.dto.ResendOtpRequest;
import com.EnglishApp.auth_service.domain.dto.VerifyEmailRequest;
import com.EnglishApp.auth_service.domain.model.EmailVerificationOtp;
import com.EnglishApp.auth_service.domain.model.Role;
import com.EnglishApp.auth_service.domain.model.User;
import com.EnglishApp.auth_service.domain.model.UserRole;
import com.EnglishApp.auth_service.domain.model.UserRoleId;
import com.EnglishApp.auth_service.event.UserRegisteredEvent;
import com.EnglishApp.auth_service.exception.EmailVerificationRequiredException;
import com.EnglishApp.auth_service.repo.RoleRepository;
import com.EnglishApp.auth_service.repo.UserRepository;
import com.EnglishApp.auth_service.repo.UserRoleRepository;
import com.EnglishApp.auth_service.service.AuthService;
import com.EnglishApp.auth_service.service.EmailOtpService;
import com.EnglishApp.auth_service.service.TokenService;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Service("authService")
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private static final String DEFAULT_ROLE = "USER";
    private static final String ADMIN_ROLE = "ADMIN";

    @Value("${app.security.web-admin-registration.invite-code:}")
    private String webAdminRegistrationInviteCode;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final EmailOtpService emailOtpService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    @Override
    public RegisterResponse register(RegisterRequest request) {
        return register(request, DEFAULT_ROLE);
    }

    @Transactional
    @Override
    public RegisterResponse registerWebAdmin(RegisterRequest request, String inviteCode) {
        validateWebAdminInviteCode(inviteCode);
        return register(request, ADMIN_ROLE);
    }

    @Transactional
    @Override
    public RegisterResponse registerAdminFromDashboard(RegisterRequest request) {
        return register(request, ADMIN_ROLE);
    }

    @Transactional(readOnly = true)
    @Override
    public AdminUserPageResponse getUsersForAdmin(int page, int size, String keyword) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be 1 to 100");
        }
        String normalizedKeyword = DataUtil.trimToDefault(keyword, null);
        Page<User> users =
                userRepository.searchForAdmin(
                        normalizedKeyword,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        List<AdminUserResponse> items =
                users.getContent().stream()
                        .map(
                                user ->
                                        new AdminUserResponse(
                                                user.getId(),
                                                user.getEmail(),
                                                user.getUsername(),
                                                user.getDisplayName(),
                                                user.getPhone(),
                                                user.getStatus(),
                                                user.getEmailVerifiedAt() != null,
                                                userRoleRepository
                                                        .findByIdUserId(user.getId())
                                                        .stream()
                                                        .map(
                                                                userRole ->
                                                                        userRole.getRole()
                                                                                .getCode())
                                                        .toList(),
                                                user.getCreatedAt()))
                        .toList();
        return new AdminUserPageResponse(
                items,
                users.getNumber(),
                users.getSize(),
                users.getTotalElements(),
                users.getTotalPages());
    }

    private RegisterResponse register(RegisterRequest request, String roleCode) {
        String email = normalizeEmail(request.email());
        String username = request.username().trim();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }

        User user =
                User.builder()
                        .email(email)
                        .phone(DataUtil.trimToDefault(request.phone(), null))
                        .username(username)
                        .displayName(DataUtil.trimToDefault(request.displayName(), null))
                        .passwordHash(passwordEncoder.encode(request.password()))
                        .status((byte) 1)
                        .build();
        User savedUser = userRepository.save(user);

        Role userRole =
                roleRepository
                        .findByCode(roleCode)
                        .orElseGet(
                                () ->
                                        roleRepository.save(
                                                Role.builder()
                                                        .code(roleCode)
                                                        .name(
                                                                ADMIN_ROLE.equals(roleCode)
                                                                        ? "Admin"
                                                                        : "User")
                                                        .description(
                                                                ADMIN_ROLE.equals(roleCode)
                                                                        ? "English App"
                                                                                + " administrator"
                                                                        : "Default English App"
                                                                                + " user")
                                                        .build()));
        userRoleRepository.save(
                UserRole.builder()
                        .id(new UserRoleId(savedUser.getId(), userRole.getId()))
                        .user(savedUser)
                        .role(userRole)
                        .build());

        EmailVerificationOtp otp = emailOtpService.createAndSendOtp(savedUser);
        eventPublisher.publishEvent(new UserRegisteredEvent(savedUser.getId()));
        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                true,
                otp.getExpiresAt(),
                "OTP sent to email");
    }

    @Transactional
    @Override
    public AuthResponse verifyEmail(VerifyEmailRequest request, HttpServletRequest httpRequest) {
        User user = getUserByEmail(request.email());
        if (user.getEmailVerifiedAt() != null) {
            return tokenService.createTokenForUser(
                    user.getUsername(), getUserAuthorities(user), httpRequest);
        }

        if (!emailOtpService.verify(user, request.otp())) {
            EmailVerificationOtp otp = emailOtpService.getLatestPendingOtp(user);
            boolean expired = emailOtpService.isExpired(otp);
            throw new EmailVerificationRequiredException(
                    user.getEmail(),
                    expired,
                    otp == null ? null : otp.getExpiresAt(),
                    expired ? "OTP expired" : "Invalid OTP");
        }

        user.setEmailVerifiedAt(DateUtils.now());
        userRepository.save(user);
        return tokenService.createTokenForUser(
                user.getUsername(), getUserAuthorities(user), httpRequest);
    }

    @Transactional
    @Override
    public RegisterResponse resendOtp(ResendOtpRequest request) {
        User user = getUserByEmail(request.email());
        if (user.getEmailVerifiedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already verified");
        }

        EmailVerificationOtp otp = emailOtpService.createAndSendOtp(user);
        return new RegisterResponse(
                user.getId(), user.getEmail(), true, otp.getExpiresAt(), "OTP resent to email");
    }

    @Transactional(readOnly = true)
    @Override
    public void ensureEmailVerified(String usernameOrEmail) {
        User user =
                userRepository
                        .findByUsername(usernameOrEmail)
                        .or(() -> userRepository.findByEmail(normalizeEmail(usernameOrEmail)))
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.UNAUTHORIZED,
                                                "Invalid username or password"));

        if (user.getEmailVerifiedAt() != null) {
            return;
        }

        EmailVerificationOtp otp = emailOtpService.getLatestPendingOtp(user);
        boolean expired = emailOtpService.isExpired(otp);
        throw new EmailVerificationRequiredException(
                user.getEmail(),
                expired,
                otp == null ? null : otp.getExpiresAt(),
                expired
                        ? "OTP expired. Please resend verification code."
                        : "Email verification required");
    }

    @Transactional(readOnly = true)
    @Override
    public String resolveUsernameOrEmail(String usernameOrEmail) {
        String identifier = usernameOrEmail.trim();
        return userRepository
                .findByEmail(normalizeEmail(identifier))
                .map(User::getUsername)
                .orElse(identifier);
    }

    private User getUserByEmail(String email) {
        return userRepository
                .findByEmail(normalizeEmail(email))
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private void validateWebAdminInviteCode(String inviteCode) {
        if (DataUtil.isNullOrEmpty(webAdminRegistrationInviteCode)) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Web admin registration is not configured");
        }
        if (DataUtil.isNullOrEmpty(inviteCode)
                || !MessageDigest.isEqual(
                        webAdminRegistrationInviteCode.getBytes(StandardCharsets.UTF_8),
                        inviteCode.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid admin invite code");
        }
    }

    private List<String> getUserAuthorities(User user) {
        return userRoleRepository.findByIdUserId(user.getId()).stream()
                .map(userRole -> "ROLE_" + userRole.getRole().getCode())
                .toList();
    }
}
