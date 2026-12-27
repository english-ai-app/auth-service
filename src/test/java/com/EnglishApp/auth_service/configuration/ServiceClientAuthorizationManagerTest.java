package com.EnglishApp.auth_service.configuration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class ServiceClientAuthorizationManagerTest {
    private final ServiceClientAuthorizationManager manager =
            new ServiceClientAuthorizationManager("gamification-service");

    private boolean allows(Authentication authentication) {
        return manager.check(() -> authentication, null).isGranted();
    }

    private Authentication token(String claim, String value) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").claim(claim, value).build();
        return new JwtAuthenticationToken(jwt);
    }

    @Test
    void allowsOnlyTheConfiguredServiceClient() {
        assertTrue(allows(token("client_id", "gamification-service")));
        assertFalse(allows(token("client_id", "content-service")));
        assertFalse(allows(token("sub", "gamification-service")));
        assertFalse(allows(new UsernamePasswordAuthenticationToken("gamification-service", "x", List.of())));
    }
}
