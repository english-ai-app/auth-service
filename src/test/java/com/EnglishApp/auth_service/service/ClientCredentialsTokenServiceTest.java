package com.EnglishApp.auth_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.EnglishApp.auth_service.configuration.OauthProperties;
import com.EnglishApp.auth_service.domain.model.OauthClient;
import com.EnglishApp.auth_service.repo.OauthClientRepository;
import com.EnglishApp.auth_service.service.impl.ClientCredentialsTokenServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

class ClientCredentialsTokenServiceTest {
    private final OauthClientRepository clientRepository = mock(OauthClientRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtEncoder jwtEncoder = mock(JwtEncoder.class);
    private final OauthProperties oauthProperties = new OauthProperties();
    private final ClientCredentialsTokenService service =
            new ClientCredentialsTokenServiceImpl(
                    clientRepository, passwordEncoder, jwtEncoder, oauthProperties);

    @BeforeEach
    void setUp() {
        oauthProperties.setDefaultAccessTokenTimeout(600);
        OauthClient client =
                OauthClient.builder()
                        .clientId("learning-service")
                        .clientSecretHash("hashed-secret")
                        .scopes("content.read content.write")
                        .status((byte) 1)
                        .build();
        when(clientRepository.findByClientId("learning-service")).thenReturn(Optional.of(client));
        when(passwordEncoder.matches("service-secret", "hashed-secret")).thenReturn(true);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(
                        Jwt.withTokenValue("service-access-token")
                                .header("alg", "RS256")
                                .claim("sub", "learning-service")
                                .build());
    }

    @Test
    void issuesTokenWithOnlyRequestedAllowedScopes() {
        var response = service.issueToken("learning-service", "service-secret", "content.read");

        assertEquals("service-access-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(600, response.expiresIn());
        assertEquals("content.read", response.scope());
        verify(jwtEncoder).encode(any(JwtEncoderParameters.class));
    }

    @Test
    void issuesTokenWithAllClientScopesWhenNoScopeIsRequested() {
        var response = service.issueToken("learning-service", "service-secret", null);

        assertEquals("content.read content.write", response.scope());
        verify(jwtEncoder).encode(any(JwtEncoderParameters.class));
    }

    @Test
    void rejectsScopesNotGrantedToClient() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.issueToken("learning-service", "service-secret", "admin"));
    }

    @Test
    void rejectsInvalidClientSecret() {
        when(passwordEncoder.matches("wrong-secret", "hashed-secret")).thenReturn(false);

        assertThrows(
                ResponseStatusException.class,
                () -> service.issueToken("learning-service", "wrong-secret", "content.read"));
    }
}
