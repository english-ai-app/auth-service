package com.EnglishApp.auth_service.service.impl;

import com.EnglishApp.auth_service.domain.dto.CreateOAuthClientRequest;
import com.EnglishApp.auth_service.domain.dto.OAuthClientResponse;
import com.EnglishApp.auth_service.domain.dto.UpdateOAuthClientScopesRequest;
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
import java.util.List;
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

        String scopes = normalizeScopes(request.getScopes());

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

    @Override
    public List<OAuthClientResponse> getClients() {
        return oauthClientRepository.findAll().stream()
                .map(client -> new OAuthClientResponse(
                        client.getClientId(),
                        client.getClientName(),
                        client.getScopes(),
                        client.getStatus()))
                .toList();
    }

    @Transactional
    @Override
    public OAuthClientResponse updateScopes(String clientId, UpdateOAuthClientScopesRequest request) {
        OauthClient client = oauthClientRepository.findByClientId(clientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OAuth client not found"));
        client.setScopes(normalizeScopes(request.getScopes()));
        OauthClient savedClient = oauthClientRepository.save(client);
        return new OAuthClientResponse(
                savedClient.getClientId(),
                savedClient.getClientName(),
                savedClient.getScopes(),
                savedClient.getStatus()
        );
    }

    private String normalizeScopes(String rawScopes) {
        TreeSet<String> parsedScopes = new TreeSet<>();
        for (String scope : rawScopes.trim().split("\\s+")) {
            if (!SCOPE_PATTERN.matcher(scope).matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OAuth scope");
            }
            parsedScopes.add(scope);
        }
        return String.join(" ", parsedScopes);
    }
}
