package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.dto.RegisterRequest;
import com.EnglishApp.auth_service.domain.dto.VerifyEmailRequest;
import com.EnglishApp.auth_service.domain.model.EmailVerificationOtp;
import com.EnglishApp.auth_service.domain.model.Role;
import com.EnglishApp.auth_service.domain.model.User;
import com.EnglishApp.auth_service.domain.model.UserRole;
import com.EnglishApp.auth_service.domain.model.UserRoleId;
import com.EnglishApp.auth_service.repo.RoleRepository;
import com.EnglishApp.auth_service.repo.UserRepository;
import com.EnglishApp.auth_service.repo.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceRegistrationTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private EmailOtpService emailOtpService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                authService,
                "webAdminRegistrationInviteCode",
                "valid-invite"
        );
    }

    private void prepareRegistration(String roleCode) {
        when(userRepository.existsByEmail("person@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("person")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass1")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(27L);
            return user;
        });
        when(emailOtpService.createAndSendOtp(any(User.class))).thenReturn(
                EmailVerificationOtp.builder()
                        .expiresAt(LocalDateTime.now().plusMinutes(5))
                        .build()
        );
        when(roleRepository.findByCode(roleCode)).thenReturn(Optional.of(
                Role.builder().id(1L).code(roleCode).name(roleCode).build()
        ));
    }

    @Test
    void publicRegistrationAssignsUserRole() {
        prepareRegistration("USER");

        authService.register(registerRequest());

        ArgumentCaptor<UserRole> userRoleCaptor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(userRoleCaptor.capture());
        assertEquals("USER", userRoleCaptor.getValue().getRole().getCode());
    }

    @Test
    void webRegistrationAssignsAdminRoleWithValidInvite() {
        prepareRegistration("ADMIN");

        authService.registerWebAdmin(registerRequest(), "valid-invite");

        ArgumentCaptor<UserRole> userRoleCaptor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(userRoleCaptor.capture());
        assertEquals("ADMIN", userRoleCaptor.getValue().getRole().getCode());
    }

    @Test
    void dashboardRegistrationAlwaysAssignsAdminRole() {
        prepareRegistration("ADMIN");

        authService.registerAdminFromDashboard(registerRequest());

        ArgumentCaptor<UserRole> userRoleCaptor = ArgumentCaptor.forClass(UserRole.class);
        verify(userRoleRepository).save(userRoleCaptor.capture());
        assertEquals("ADMIN", userRoleCaptor.getValue().getRole().getCode());
    }

    @Test
    void webRegistrationRejectsInvalidInviteBeforeCreatingUser() {
        assertThrows(
                ResponseStatusException.class,
                () -> authService.registerWebAdmin(registerRequest(), "invalid-invite")
        );

        verifyNoInteractions(
                userRepository,
                roleRepository,
                userRoleRepository,
                emailOtpService,
                passwordEncoder,
                tokenService,
                eventPublisher
        );
    }

    @Test
    void emailVerificationIssuesTokenWithAssignedUserRole() {
        User user = User.builder()
                .id(27L)
                .email("person@example.com")
                .username("person")
                .emailVerifiedAt(LocalDateTime.now())
                .build();
        Role role = Role.builder().id(1L).code("USER").name("User").build();
        UserRole userRole = UserRole.builder()
                .id(new UserRoleId(27L, 1L))
                .user(user)
                .role(role)
                .build();
        HttpServletRequest httpRequest = mock(HttpServletRequest.class);

        when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.of(user));
        when(userRoleRepository.findByIdUserId(27L)).thenReturn(List.of(userRole));

        authService.verifyEmail(
                new VerifyEmailRequest("person@example.com", "123456"),
                httpRequest
        );

        verify(tokenService).createTokenForUser(
                "person",
                List.of("ROLE_USER"),
                httpRequest
        );
    }

    private RegisterRequest registerRequest() {
        return new RegisterRequest(
                "person@example.com",
                null,
                "person",
                "StrongPass1",
                "Person"
        );
    }
}
