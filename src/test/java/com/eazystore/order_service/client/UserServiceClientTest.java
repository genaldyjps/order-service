package com.eazystore.order_service.client;

import com.eazystore.store_common.client.UserServiceClient;
import com.eazystore.store_common.client.dto.UserResponse;
import com.eazystore.store_common.exception.UserNotFoundException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserServiceClientTest {

    private MockWebServer mockWebServer;
    private UserServiceClient userServiceClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        WebClient webClient = WebClient.builder()
                .baseUrl(mockWebServer.url("/").toString())
                .build();
        userServiceClient = new UserServiceClient(webClient);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    @DisplayName("getUserById - success - returns user response")
    void getUserById_success() throws JsonProcessingException {
        // Given
        UserResponse expectedUser = UserResponse.builder()
                .userId("user-1")
                .username("testuser")
                .email("test@example.com")
                .build();

        mockWebServer.enqueue(new MockResponse()
                .setBody(objectMapper.writeValueAsString(expectedUser))
                .addHeader("Content-Type", "application/json"));

        // When
        UserResponse result = userServiceClient.getUserById("user-1").block();

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo("user-1");
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("getUserById - not found - throws UserNotFoundException")
    void getUserById_notFound_throwsUserNotFoundException() {
        // Given
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(404)
                .setBody("{\"message\":\"User not found\"}")
                .addHeader("Content-Type", "application/json"));

        // When & Then
        assertThatThrownBy(() -> userServiceClient.getUserById("invalid-id").block())
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("invalid-id");
    }

    @Test
    @DisplayName("getUserById - server error - throws RuntimeException")
    void getUserById_serverError_throwsException() {
        // Given
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500)
                .setBody("{\"message\":\"Internal Server Error\"}")
                .addHeader("Content-Type", "application/json"));

        // When & Then
        assertThatThrownBy(() -> userServiceClient.getUserById("user-1").block())
                .isInstanceOf(RuntimeException.class);
    }
}
