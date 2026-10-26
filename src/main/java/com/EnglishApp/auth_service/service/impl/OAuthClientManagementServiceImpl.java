package com.EnglishApp.auth_service.service.impl;

import com.EnglishApp.auth_service.domain.dto.CreateOAuthClientRequest;
import com.EnglishApp.auth_service.domain.dto.OAuthClientResponse;
import com.EnglishApp.auth_service.domain.model.OauthClient;
import com.EnglishApp.auth_service.repo.OauthClientRepository;
import com.EnglishApp.auth_service.service.OAuthClientManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.TreeSet;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class OAuthClientManagementServiceImpl implements OAuthClientManagementService {
    private static final Pattern SCOPE_PATTERN = Pattern.compile("[A-Za-z0-9._:-]+");

    private final OauthClientRepository oauthClientRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    @Override
    public OAuthClientResponse createClient(CreateOAuthClientRequest request) {
        String clientId = request.getClientId().trim();
        if (oauthClientRepository.existsByClientId(clientId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "OAuth client already exists");
        }

        TreeSet<String> parsedScopes = new TreeSet<>();
        for (String scope : request.getScopes().trim().split("\\s+")) {
            if (!SCOPE_PATTERN.matcher(scope).matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OAuth scope");
            }
            parsedScopes.add(scope);
        }
        String scopes = String.join(" ", parsedScopes);

        OauthClient client = OauthClient.builder()
                .clientId(clientId)
                .clientSecretHash(passwordEncoder.encode(request.getClientSecret()))
                .clientName(request.getClientName().trim())
                .scopes(scopes)
                .status((byte) 1)
                .build();
        OauthClient savedClient = oauthClientRepository.save(client);

        return new OAuthClientResponse(
                savedClient.getClientId(),
                savedClient.getClientName(),
                savedClient.getScopes(),
                savedClient.getStatus()
        );
    }
}
