package com.EnglishApp.auth_service.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateOAuthClientScopesRequest {
    @NotBlank
    @Size(max = 512)
    private String scopes;
}
