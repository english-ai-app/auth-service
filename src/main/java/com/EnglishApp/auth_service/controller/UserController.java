package com.EnglishApp.auth_service.controller;

import com.EnglishApp.auth_service.domain.dto.ApiResponse;
import com.EnglishApp.auth_service.domain.dto.UserProfileResponse;
import com.EnglishApp.auth_service.domain.dto.UserProfileUpdateRequest;
import com.EnglishApp.auth_service.domain.model.User;
import com.EnglishApp.auth_service.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class UserController {
    private final UserRepository userRepository;

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> getCurrentUser(Authentication authentication) {
        return ApiResponse.success(
                "Profile retrieved successfully",
                toProfile(getCurrentUser(authentication.getName()))
        );
    }

    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> updateCurrentUser(
            Authentication authentication,
            @Valid @RequestBody UserProfileUpdateRequest request
    ) {
        User user = getCurrentUser(authentication.getName());
        user.setDisplayName(request.displayName().trim());
        user.setPhone(blankToNull(request.phone()));
        user.setBio(blankToNull(request.bio()));
        user.setAvatarUrl(blankToNull(request.avatarUrl()));
        User savedUser = userRepository.save(user);
        return ApiResponse.success("Profile updated successfully", toProfile(savedUser));
    }

    private UserProfileResponse toProfile(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                user.getUsername(),
                user.getDisplayName(),
                user.getAvatarUrl(),
                user.getBio(),
                user.getCreatedAt()
        );
    }

    private User getCurrentUser(String principalName) {
        return userRepository.findByUsername(principalName)
                .or(() -> userRepository.findByEmail(principalName.trim().toLowerCase()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
