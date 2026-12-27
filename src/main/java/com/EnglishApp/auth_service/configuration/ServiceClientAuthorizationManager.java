package com.EnglishApp.auth_service.configuration;

import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

/** Chỉ cho phép access token client credentials của đúng một service. */
@RequiredArgsConstructor
public class ServiceClientAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {
    private final String allowedClientId;

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, RequestAuthorizationContext context) {
        Object principal = authentication.get().getPrincipal();
        boolean allowed = principal instanceof Jwt jwt
                && allowedClientId.equals(jwt.getClaimAsString("client_id"));
        return new AuthorizationDecision(allowed);
    }
}
