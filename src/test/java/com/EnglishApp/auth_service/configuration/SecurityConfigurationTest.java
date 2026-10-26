package com.EnglishApp.auth_service.configuration;

import com.EnglishApp.auth_service.service.LoginAttemptService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SecurityConfigurationTest {
    @Test
    void mapsRoleAndScopeClaimsToAuthorities() {
        SecurityConfiguration configuration = new SecurityConfiguration(mock(LoginAttemptService.class));
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("scope", "content.read")
                .claim("roles", List.of("ROLE_ADMIN"))
                .build();

        var authentication = configuration.jwtAuthenticationConverter().convert(jwt);

        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
        assertTrue(authentication.getAuthorities().contains(new SimpleGrantedAuthority("SCOPE_content.read")));
    }
}
