package com.eazystore.order_service.service.impl;

import com.eazystore.store_common.client.ProductServiceClient;
import com.eazystore.order_service.dto.CartItemRequest;
import com.eazystore.store_common.client.dto.ProductResponse;
import com.eazystore.store_common.exception.ProductNotFoundException;
import com.eazystore.order_service.mapper.CartItemMapper;
import com.eazystore.order_service.model.CartItem;
import com.eazystore.order_service.repository.CartItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private CartItemMapper cartItemMapper;

    @Mock
    private ProductServiceClient productServiceClient;

    @InjectMocks
    private CartServiceImpl cartService;

    // === addToCart tests ===

    @Test
    @DisplayName("addToCart - new item - saves successfully")
    void addToCart_newItem_savesSuccessfully() {
        // Given
        String userId = "user-1";
        CartItemRequest request = buildCartItemRequest(1L, 2, new BigDecimal("29.99"));
        ProductResponse product = buildProductResponse(1L);
        CartItem mappedCartItem = buildCartItem(null, userId, 1L, 2, new BigDecimal("29.99"));
        CartItem savedCartItem = buildCartItem(1L, userId, 1L, 2, new BigDecimal("29.99"));

        when(productServiceClient.getProductById(1L)).thenReturn(Mono.just(product));
        when(cartItemRepository.findByUserIdAndProductId(userId, 1L)).thenReturn(Optional.empty());
        when(cartItemMapper.toCartItem(request, userId)).thenReturn(mappedCartItem);
        when(cartItemRepository.save(mappedCartItem)).thenReturn(savedCartItem);

        // When
        CartItem result = cartService.addToCart(userId, request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getProductId()).isEqualTo(1L);
        verify(productServiceClient, times(1)).getProductById(1L);
        verify(cartItemMapper, times(1)).toCartItem(request, userId);
        verify(cartItemRepository, times(1)).save(mappedCartItem);
    }

    @Test
    @DisplayName("addToCart - existing item - updates quantity and price")
    void addToCart_existingItem_updatesQuantity() {
        // Given
        String userId = "user-1";
        CartItemRequest request = buildCartItemRequest(1L, 5, new BigDecimal("29.99"));
        ProductResponse product = buildProductResponse(1L);
        CartItem existingItem = buildCartItem(1L, userId, 1L, 2, new BigDecimal("29.99"));
        CartItem updatedItem = buildCartItem(1L, userId, 1L, 5, new BigDecimal("29.99"));

        when(productServiceClient.getProductById(1L)).thenReturn(Mono.just(product));
        when(cartItemRepository.findByUserIdAndProductId(userId, 1L)).thenReturn(Optional.of(existingItem));
        when(cartItemRepository.save(existingItem)).thenReturn(updatedItem);

        // When
        CartItem result = cartService.addToCart(userId, request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getQuantity()).isEqualTo(5);
        verify(cartItemMapper, never()).toCartItem(any(CartItemRequest.class), eq(userId));
        verify(cartItemRepository, times(1)).save(existingItem);
    }

    @Test
    @DisplayName("addToCart - product not found - throws ProductNotFoundException")
    void addToCart_productNotFound_throwsException() {
        // Given
        String userId = "user-1";
        CartItemRequest request = buildCartItemRequest(999L, 1, new BigDecimal("10.00"));

        when(productServiceClient.getProductById(999L))
                .thenReturn(Mono.error(ProductNotFoundException.withId(999L)));

        // When & Then
        assertThatThrownBy(() -> cartService.addToCart(userId, request))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("999");
        verify(cartItemRepository, never()).save(any());
    }

    // === getCart tests ===

    @Test
    @DisplayName("getCart - returns items for user")
    void getCart_returnsItems() {
        // Given
        String userId = "user-1";
        List<CartItem> cartItems = List.of(
                buildCartItem(1L, userId, 1L, 2, new BigDecimal("29.99")),
                buildCartItem(2L, userId, 2L, 1, new BigDecimal("49.99"))
        );
        when(cartItemRepository.findByUserId(userId)).thenReturn(cartItems);

        // When
        List<CartItem> result = cartService.getCart(userId);

        // Then
        assertThat(result).hasSize(2);
        verify(cartItemRepository, times(1)).findByUserId(userId);
    }

    @Test
    @DisplayName("getCart - empty cart - returns empty list")
    void getCart_emptyCart_returnsEmptyList() {
        // Given
        String userId = "user-1";
        when(cartItemRepository.findByUserId(userId)).thenReturn(Collections.emptyList());

        // When
        List<CartItem> result = cartService.getCart(userId);

        // Then
        assertThat(result).isEmpty();
        verify(cartItemRepository, times(1)).findByUserId(userId);
    }

    // === deleteItemFromCart tests ===

    @Test
    @DisplayName("deleteItemFromCart - deletes successfully")
    void deleteItemFromCart_success() {
        // Given
        String userId = "user-1";
        Long productId = 1L;

        // When
        cartService.deleteItemFromCart(userId, productId);

        // Then
        verify(cartItemRepository, times(1)).deleteByUserIdAndProductId(userId, productId);
    }

    // === clearCart tests ===

    @Test
    @DisplayName("clearCart - clears all items for user")
    void clearCart_success() {
        // Given
        String userId = "user-1";

        // When
        cartService.clearCart(userId);

        // Then
        verify(cartItemRepository, times(1)).deleteByUserId(userId);
    }

    // === Helper methods ===

    private CartItemRequest buildCartItemRequest(Long productId, Integer quantity, BigDecimal price) {
        return CartItemRequest.builder()
                .productId(productId)
                .quantity(quantity)
                .price(price)
                .build();
    }

    private CartItem buildCartItem(Long id, String userId, Long productId, Integer quantity, BigDecimal price) {
        return CartItem.builder()
                .id(id)
                .userId(userId)
                .productId(productId)
                .quantity(quantity)
                .price(price)
                .build();
    }

    private ProductResponse buildProductResponse(Long productId) {
        return ProductResponse.builder()
                .productId(productId)
                .name("Test Product")
                .description("Test Description")
                .price(new BigDecimal("29.99"))
                .stockQuantity(100)
                .build();
    }
}
