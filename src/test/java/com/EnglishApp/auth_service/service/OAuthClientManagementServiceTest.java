package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.dto.CreateOAuthClientRequest;
import com.EnglishApp.auth_service.domain.dto.OAuthClientResponse;
import com.EnglishApp.auth_service.domain.dto.UpdateOAuthClientScopesRequest;
import com.EnglishApp.auth_service.domain.model.OauthClient;
import com.EnglishApp.auth_service.repo.OauthClientRepository;
import com.EnglishApp.auth_service.service.impl.OAuthClientManagementServiceImpl;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OAuthClientManagementServiceTest {
    private final OauthClientRepository clientRepository = mock(OauthClientRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final OAuthClientManagementService service = new OAuthClientManagementServiceImpl(
            clientRepository,
            passwordEncoder
    );

    @Test
    void acceptsRequestedLearningServiceSecretLength() {
        CreateOAuthClientRequest request = new CreateOAuthClientRequest();
        request.setClientId("learning-service");
        request.setClientSecret("LearningService-Dev-2026");
        request.setClientName("Learning Service");
        request.setScopes("content.read");

        try (var validatorFactory = Validation.buildDefaultValidatorFactory()) {
            assertTrue(validatorFactory.getValidator().validate(request).isEmpty());
        }
    }

    @Test
    void createsClientWithHashedSecretAndNormalizedScopes() {
        CreateOAuthClientRequest request = new CreateOAuthClientRequest();
        request.setClientId(" learning-service ");
        request.setClientSecret("a-long-client-secret-that-is-at-least-32-chars");
        request.setClientName(" Learning Service ");
        request.setScopes("content.write content.read content.read");

        when(clientRepository.existsByClientId("learning-service")).thenReturn(false);
        when(passwordEncoder.encode(request.getClientSecret())).thenReturn("bcrypt-hash");
        when(clientRepository.save(any(OauthClient.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OAuthClientResponse response = service.createClient(request);

        assertEquals("learning-service", response.getClientId());
        assertEquals("Learning Service", response.getClientName());
        assertEquals("content.read content.write", response.getScopes());
        assertEquals((byte) 1, response.getStatus());
        verify(passwordEncoder).encode(request.getClientSecret());
        verify(clientRepository).save(any(OauthClient.class));
    }

    @Test
    void rejectsDuplicateClientId() {
        CreateOAuthClientRequest request = new CreateOAuthClientRequest();
        request.setClientId("learning-service");
        request.setClientSecret("a-long-client-secret-that-is-at-least-32-chars");
        request.setClientName("Learning Service");
        request.setScopes("content.read");
        when(clientRepository.existsByClientId("learning-service")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createClient(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void rejectsInvalidScope() {
        CreateOAuthClientRequest request = new CreateOAuthClientRequest();
        request.setClientId("learning-service");
        request.setClientSecret("a-long-client-secret-that-is-at-least-32-chars");
        request.setClientName("Learning Service");
        request.setScopes("content.read;admin");
        when(clientRepository.existsByClientId("learning-service")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createClient(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void updatesExistingClientScopesWithoutChangingItsSecret() {
        OauthClient existing = OauthClient.builder()
                .clientId("learning-service")
                .clientName("Learning Service")
                .clientSecretHash("existing-hash")
                .scopes("content.read")
                .status((byte) 1)
                .build();
        UpdateOAuthClientScopesRequest request = new UpdateOAuthClientScopesRequest();
        request.setScopes("ai.exercise.generate content.read");
        when(clientRepository.findByClientId("learning-service")).thenReturn(java.util.Optional.of(existing));
        when(clientRepository.save(existing)).thenReturn(existing);

        OAuthClientResponse response = service.updateScopes("learning-service", request);

        assertEquals("ai.exercise.generate content.read", response.getScopes());
        assertEquals("existing-hash", existing.getClientSecretHash());
        verify(clientRepository).save(existing);
    }

    @Test
    void rejectsUpdateWithInvalidScope() {
        UpdateOAuthClientScopesRequest request = new UpdateOAuthClientScopesRequest();
        request.setScopes("ai.exercise.generate;admin");
        when(clientRepository.findByClientId("learning-service")).thenReturn(java.util.Optional.of(
                OauthClient.builder().clientId("learning-service").build()
        ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateScopes("learning-service", request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
