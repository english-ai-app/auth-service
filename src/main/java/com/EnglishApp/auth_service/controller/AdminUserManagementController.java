package com.EnglishApp.auth_service.controller;

import com.EnglishApp.auth_service.domain.dto.AdminUserPageResponse;
import com.EnglishApp.auth_service.domain.dto.ApiResponse;
import com.EnglishApp.auth_service.domain.dto.RegisterRequest;
import com.EnglishApp.auth_service.domain.dto.RegisterResponse;
import com.EnglishApp.auth_service.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/admin/users")
@RequiredArgsConstructor
public class AdminUserManagementController {
    private final AuthService authService;

    @GetMapping
    public ApiResponse<AdminUserPageResponse> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.success("Users retrieved successfully", authService.getUsersForAdmin(page, size, keyword));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RegisterResponse> createAdmin(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(
                "Administrator created successfully. Email verification is required.",
                authService.registerAdminFromDashboard(request)
        );
    }
}
