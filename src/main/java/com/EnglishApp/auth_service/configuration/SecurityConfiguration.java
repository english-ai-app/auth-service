package com.EnglishApp.auth_service.configuration;

import com.EnglishApp.auth_service.service.LoginAttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(OauthProperties.class)
@RequiredArgsConstructor
public class SecurityConfiguration {
    private final LoginAttemptService loginAttemptService;

    @Bean
    @Order(1)
    public SecurityFilterChain oauthTokenSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/oauth/token")
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain publicLoginSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/api/auth/login")
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(3)
    public SecurityFilterChain securityFilterChain(HttpSecurity http, @Value("${app.security.oauth-client-registration.require-admin:true}") boolean requireAdmin,
                                                   @Value("${app.security.internal.public-profile-client-id}") String publicProfileClientId) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(
                                "/",
                                "/api/auth/login",
                                "/api/auth/register",
                                "/api/auth/register/web-admin",
                                "/api/auth/verify-email",
                                "/api/auth/resend-otp",
                                "/api/auth/refresh",
                                "/api/auth/logout",
                                "/.well-known/jwks.json",
                                "/actuator/health",
                                "/actuator/info"
                        ).permitAll();
                    auth.requestMatchers("/api/auth/internal/public-profiles")
                            .access(new ServiceClientAuthorizationManager(publicProfileClientId));
                    auth.requestMatchers("/api/auth/admin/**").hasRole("ADMIN");
                    auth.requestMatchers(HttpMethod.GET, "/api/auth/oauth-clients").hasRole("ADMIN");
                    auth.requestMatchers(HttpMethod.PUT, "/api/auth/oauth-clients/**").hasRole("ADMIN");
                    if (requireAdmin) {
                        auth.requestMatchers(HttpMethod.POST, "/api/auth/oauth-clients").hasRole("ADMIN");
                    } else {
                        auth.requestMatchers(HttpMethod.POST, "/api/auth/oauth-clients").permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .httpBasic(Customizer.withDefaults())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(jwtAuthenticationConverter())
                ))
                .build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopeAuthorities = new JwtGrantedAuthoritiesConverter();
        JwtGrantedAuthoritiesConverter roleAuthorities = new JwtGrantedAuthoritiesConverter();
        roleAuthorities.setAuthoritiesClaimName("roles");
        roleAuthorities.setAuthorityPrefix("");

        Converter<Jwt, Collection<GrantedAuthority>> authoritiesConverter = jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>(scopeAuthorities.convert(jwt));
            authorities.addAll(roleAuthorities.convert(jwt));
            return authorities;
        };
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(username -> {
            if (loginAttemptService.isBlocked(username)) {
                throw new LockedException("Exceeded login attempt limit");
            }
            return userDetailsService.loadUserByUsername(username);
        });
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
                "Origin",
                "Authorization",
                "X-Requested-With",
                "Content-Type",
                "Accept-Language",
                "X-Tenant",
                "X-System-Type",
                "X-Admin-Invite-Code",
                "X-B3-TraceId",
                "X-B3-SpanId"
        ));
        configuration.setExposedHeaders(List.of("X-B3-TraceId", "X-B3-SpanId"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
