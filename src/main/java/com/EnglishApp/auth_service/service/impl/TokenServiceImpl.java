package com.EnglishApp.auth_service.service.impl;

import com.EnglishApp.auth_service.common.Constants;
import com.EnglishApp.auth_service.common.DataUtil;
import com.EnglishApp.auth_service.common.DateUtils;
import com.EnglishApp.auth_service.configuration.OauthProperties;
import com.EnglishApp.auth_service.domain.dto.AuthResponse;
import com.EnglishApp.auth_service.domain.model.RefreshToken;
import com.EnglishApp.auth_service.domain.model.User;
import com.EnglishApp.auth_service.repo.RefreshTokenRepository;
import com.EnglishApp.auth_service.repo.UserRepository;
import com.EnglishApp.auth_service.repo.UserRoleRepository;
import com.EnglishApp.auth_service.service.TokenService;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service("tokenService")
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final JwtEncoder jwtEncoder;
    private final OauthProperties oauthProperties;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional
    @Override
    public AuthResponse createToken(Authentication authentication, HttpServletRequest request) {
        String username = authentication.getName();
        List<String> roles =
                authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList();

        return createTokenForUser(username, roles, request);
    }

    @Transactional
    @Override
    public AuthResponse createTokenForUser(
            String username, List<String> roles, HttpServletRequest request) {
        User user =
                userRepository
                        .findByUsername(username)
                        .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return issueTokens(user, roles, request);
    }

    @Transactional
    @Override
    public AuthResponse refresh(String rawRefreshToken, HttpServletRequest request) {
        RefreshToken storedToken =
                refreshTokenRepository
                        .findByTokenHashForUpdate(hashToken(rawRefreshToken))
                        .filter(token -> token.getRevokedAt() == null)
                        .filter(token -> token.getExpiresAt().isAfter(DateUtils.now()))
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.UNAUTHORIZED,
                                                "Refresh token is invalid or expired"));

        User user = storedToken.getUser();
        if (!Byte.valueOf((byte) 1).equals(user.getStatus()) || user.getEmailVerifiedAt() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "User account is not active");
        }

        storedToken.setRevokedAt(DateUtils.now());
        refreshTokenRepository.save(storedToken);

        List<String> roles =
                userRoleRepository.findByIdUserId(user.getId()).stream()
                        .map(userRole -> "ROLE_" + userRole.getRole().getCode())
                        .toList();
        return issueTokens(user, roles, request);
    }

    @Transactional
    @Override
    public void revoke(String rawRefreshToken) {
        refreshTokenRepository
                .findByTokenHash(hashToken(rawRefreshToken))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(
                        token -> {
                            token.setRevokedAt(DateUtils.now());
                            refreshTokenRepository.save(token);
                        });
    }

    private AuthResponse issueTokens(User user, List<String> roles, HttpServletRequest request) {
        String username = user.getUsername();
        Instant now = DateUtils.instantNow();
        Instant expiresAt = now.plusSeconds(oauthProperties.getDefaultAccessTokenTimeout());

        Map<String, Object> actionUser =
                Map.of(
                        "staffCode",
                        username,
                        "ipAddress",
                        clientIp(request),
                        "systemType",
                        request.getHeader("X-System-Type") == null
                                ? "ENGLISH_APP"
                                : request.getHeader("X-System-Type"));

        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .id(UUID.randomUUID().toString())
                        .issuer(oauthProperties.getIssuer())
                        .issuedAt(now)
                        .expiresAt(expiresAt)
                        .subject(username)
                        .claim("userId", user.getId())
                        .claim("scope", String.join(" ", roles))
                        .claim("roles", roles)
                        .claim(Constants.ACTION_USER, actionUser)
                        .claim(
                                Constants.TENANT,
                                request.getHeader("X-Tenant") == null
                                        ? "default"
                                        : request.getHeader("X-Tenant"))
                        .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        String refreshToken = generateRefreshToken();
        refreshTokenRepository.save(
                RefreshToken.builder()
                        .user(user)
                        .tokenHash(hashToken(refreshToken))
                        .deviceInfo(request.getHeader("User-Agent"))
                        .expiresAt(
                                DateUtils.now()
                                        .plusSeconds(
                                                oauthProperties.getDefaultRefreshTokenTimeout()))
                        .build());

        return new AuthResponse(
                accessToken,
                "Bearer",
                oauthProperties.getDefaultAccessTokenTimeout(),
                user.getUsername(),
                user.getId(),
                roles,
                refreshToken);
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[64];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (DataUtil.hasText(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
