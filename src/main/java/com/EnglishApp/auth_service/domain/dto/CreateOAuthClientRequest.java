package com.EnglishApp.auth_service.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateOAuthClientRequest {
    @NotBlank
    @Size(max = 128)
    private String clientId;

    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9._~!@#$%^&*()+=-]{24,72}")
    private String clientSecret;

    @NotBlank
    @Size(max = 128)
    private String clientName;

    @NotBlank
    @Size(max = 512)
    private String scopes;
}
