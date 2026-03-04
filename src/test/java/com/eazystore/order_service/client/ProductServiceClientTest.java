package com.eazystore.order_service.client;

import com.eazystore.store_common.client.ProductServiceClient;
import com.eazystore.store_common.client.dto.ProductResponse;
import com.eazystore.store_common.exception.ProductNotFoundException;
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
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductServiceClientTest {

    private MockWebServer mockWebServer;
    private ProductServiceClient productServiceClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        WebClient webClient = WebClient.builder()
                .baseUrl(mockWebServer.url("/").toString())
                .build();
        productServiceClient = new ProductServiceClient(webClient);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    @DisplayName("getProductById - success - returns product response")
    void getProductById_success() throws JsonProcessingException {
        // Given
        ProductResponse expectedProduct = ProductResponse.builder()
                .productId(1L)
                .name("Test Product")
                .description("Test Description")
                .price(new BigDecimal("29.99"))
                .stockQuantity(100)
                .build();

        mockWebServer.enqueue(new MockResponse()
                .setBody(objectMapper.writeValueAsString(expectedProduct))
                .addHeader("Content-Type", "application/json"));

        // When
        ProductResponse result = productServiceClient.getProductById(1L).block();

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getProductId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Test Product");
        assertThat(result.getPrice()).isEqualByComparingTo(new BigDecimal("29.99"));
    }

    @Test
    @DisplayName("getProductById - not found - throws ProductNotFoundException")
    void getProductById_notFound_throwsProductNotFoundException() {
        // Given
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(404)
                .setBody("{\"message\":\"Product not found\"}")
                .addHeader("Content-Type", "application/json"));

        // When & Then
        assertThatThrownBy(() -> productServiceClient.getProductById(999L).block())
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    @DisplayName("getProductById - server error - throws RuntimeException")
    void getProductById_serverError_throwsException() {
        // Given
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500)
                .setBody("{\"message\":\"Internal Server Error\"}")
                .addHeader("Content-Type", "application/json"));

        // When & Then
        assertThatThrownBy(() -> productServiceClient.getProductById(1L).block())
                .isInstanceOf(RuntimeException.class);
    }
}
