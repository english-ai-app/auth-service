package com.EnglishApp.auth_service.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserResponse {
    private Long id;
    private String email;
    private String username;
    private String displayName;
    private String phone;
    private Byte status;
    private boolean emailVerified;
    private List<String> roles;
    private LocalDateTime createdAt;
}
