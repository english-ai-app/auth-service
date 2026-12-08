package com.EnglishApp.auth_service.controller;

import com.EnglishApp.auth_service.domain.dto.*;
import com.EnglishApp.auth_service.repo.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth/internal/public-profiles")
public class InternalPublicProfileController {
    private final UserRepository users;

    @Value("${services.gamification.token:}")
    private String token;

    @PostMapping
    public ApiResponse<List<PublicProfileResponse>> profiles(@RequestHeader(value = "X-Gamification-Token", defaultValue = "") String supplied, @RequestBody List<Long> ids) {
        if (token.isBlank() || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Service authentication required");
        }
        if (ids == null || ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Danh sách người học không hợp lệ");
        }
        return ApiResponse.success(
                "Đã tải hồ sơ công khai",
                users.findAllById(ids).stream()
                        .filter(user -> Byte.valueOf((byte) 1).equals(user.getStatus()))
                        .map(
                                user ->
                                        new PublicProfileResponse(
                                                user.getId(), user.getDisplayName(), user.getAvatarUrl()))
                        .toList());
    }
}
