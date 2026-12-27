package com.EnglishApp.auth_service.controller;

import com.EnglishApp.auth_service.domain.dto.*;
import com.EnglishApp.auth_service.repo.UserRepository;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth/internal/public-profiles")
public class InternalPublicProfileController {
    private final UserRepository users;

    @PostMapping
    public ApiResponse<List<PublicProfileResponse>> profiles(@RequestBody List<Long> ids) {
        if (ids == null || ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Danh sách người học không hợp lệ");
        }

        List <PublicProfileResponse> data = users.findAllById(ids).stream()
                .filter(user -> Byte.valueOf((byte) 1).equals(user.getStatus()))
                .map(user ->
                        new PublicProfileResponse(
                                user.getId(), user.getDisplayName(), user.getAvatarUrl()))
                .toList();

        return ApiResponse.success("Đã tải hồ sơ công khai",data);

    }
}
