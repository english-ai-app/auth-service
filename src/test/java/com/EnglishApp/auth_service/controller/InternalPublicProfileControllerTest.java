package com.EnglishApp.auth_service.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.EnglishApp.auth_service.domain.model.User;
import com.EnglishApp.auth_service.repo.UserRepository;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class InternalPublicProfileControllerTest {
  private final UserRepository users = mock(UserRepository.class);
  private MockMvc http;

  @BeforeEach
  void configure() {
    var controller = new InternalPublicProfileController(users);
    ReflectionTestUtils.setField(controller, "token", "test-token");
    http = MockMvcBuilders.standaloneSetup(controller).build();
  }

  @Test
  void exposesOnlyPublicProfileFieldsForTrustedBatchRequest() throws Exception {
    when(users.findAllById(any()))
        .thenReturn(
            List.of(
                User.builder()
                    .id(7L)
                    .displayName("Người học")
                    .avatarUrl("https://example.com/avatar.png")
                    .email("private@example.com")
                    .passwordHash("private-hash")
                    .status((byte) 1)
                    .build()));
    http.perform(
            post("/api/auth/internal/public-profiles")
                .header("X-Gamification-Token", "test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[7]"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].userId").value(7))
        .andExpect(jsonPath("$.data[0].displayName").value("Người học"))
        .andExpect(jsonPath("$.data[0].email").doesNotExist())
        .andExpect(jsonPath("$.data[0].passwordHash").doesNotExist());
  }

  @Test
  void rejectsMissingTokenBeforeReadingUsers() throws Exception {
    http.perform(
            post("/api/auth/internal/public-profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[7]"))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(users);
  }
}
