package com.EnglishApp.auth_service.controller;

import com.EnglishApp.auth_service.domain.dto.OAuthTokenResponse;
import com.EnglishApp.auth_service.service.ClientCredentialsTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@RestController
@RequiredArgsConstructor
public class OAuthTokenController {
    private final ClientCredentialsTokenService tokenService;

    @PostMapping(value = "/oauth/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public OAuthTokenResponse token(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam("grant_type") String grantType,
            @RequestParam(value = "scope", required = false) String scope
    ) {
        if (!"client_credentials".equals(grantType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported grant type");
        }

        String[] credentials = parseBasicCredentials(authorization);
        return tokenService.issueToken(credentials[0], credentials[1], scope);
    }

    private String[] parseBasicCredentials(String authorization) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Basic ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Client authentication is required");
        }

        try {
            String decoded = new String(
                    Base64.getDecoder().decode(authorization.substring("Basic ".length())),
                    StandardCharsets.UTF_8
            );
            int separator = decoded.indexOf(':');
            if (separator <= 0) {
                throw new IllegalArgumentException("Malformed Basic credentials");
            }
            return new String[] { decoded.substring(0, separator), decoded.substring(separator + 1) };
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid client credentials");
        }
    }
}
