package com.EnglishApp.auth_service.service.impl;

import com.EnglishApp.auth_service.common.DataUtil;
import com.EnglishApp.auth_service.common.DateUtils;
import com.EnglishApp.auth_service.configuration.OauthProperties;
import com.EnglishApp.auth_service.domain.dto.OAuthTokenResponse;
import com.EnglishApp.auth_service.domain.model.OauthClient;
import com.EnglishApp.auth_service.repo.OauthClientRepository;
import com.EnglishApp.auth_service.service.ClientCredentialsTokenService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service("clientCredentialsTokenService")
@RequiredArgsConstructor
public class ClientCredentialsTokenServiceImpl implements ClientCredentialsTokenService {
    private final OauthClientRepository oauthClientRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final OauthProperties oauthProperties;

    @Override
    public OAuthTokenResponse issueToken(
            String clientId, String clientSecret, String requestedScope) {
        OauthClient client =
                oauthClientRepository
                        .findByClientId(clientId)
                        .filter(candidate -> Byte.valueOf((byte) 1).equals(candidate.getStatus()))
                        .filter(
                                candidate ->
                                        passwordEncoder.matches(
                                                clientSecret, candidate.getClientSecretHash()))
                        .orElseThrow(this::invalidClient);

        Set<String> allowedScopes = parseScopes(client.getScopes());
        Set<String> grantedScopes =
                DataUtil.isNullOrEmpty(requestedScope)
                        ? allowedScopes
                        : parseScopes(requestedScope);

        if (grantedScopes.isEmpty() || !allowedScopes.containsAll(grantedScopes)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid scope");
        }

        Instant now = DateUtils.instantNow();
        long expiresIn = oauthProperties.getDefaultAccessTokenTimeout();
        String scope = grantedScopes.stream().sorted().collect(Collectors.joining(" "));
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .issuer(oauthProperties.getIssuer())
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(expiresIn))
                        .subject(client.getClientId())
                        .claim("client_id", client.getClientId())
                        .claim("scope", scope)
                        .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        return new OAuthTokenResponse(accessToken, "Bearer", expiresIn, scope);
    }

    private Set<String> parseScopes(String scopes) {
        if (DataUtil.isNullOrEmpty(scopes)) {
            return Set.of();
        }
        return Arrays.stream(scopes.trim().split("\\s+"))
                .filter(scope -> !scope.isBlank())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private ResponseStatusException invalidClient() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid client credentials");
    }
}
