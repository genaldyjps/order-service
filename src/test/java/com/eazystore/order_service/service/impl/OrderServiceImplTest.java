package com.eazystore.order_service.service.impl;

import com.eazystore.store_common.client.ProductServiceClient;
import com.eazystore.store_common.client.UserServiceClient;
import com.eazystore.order_service.dto.OrderResponse;
import com.eazystore.store_common.client.dto.UserResponse;
import com.eazystore.store_common.exception.ResourceNotFoundException;
import com.eazystore.store_common.exception.UserNotFoundException;
import com.eazystore.order_service.mapper.OrderMapper;
import com.eazystore.order_service.model.CartItem;
import com.eazystore.order_service.model.Order;
import com.eazystore.order_service.model.OrderStatus;
import com.eazystore.order_service.repository.CartItemRepository;
import com.eazystore.order_service.repository.OrderRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private UserServiceClient userServiceClient;

    @Mock
    private ProductServiceClient productServiceClient;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Captor
    private ArgumentCaptor<Order> orderCaptor;

    // === createOrder tests ===

    @Test
    @DisplayName("createOrder - success - creates order from cart items")
    void createOrder_success() {
        // Given
        String userId = "user-1";
        UserResponse userResponse = buildUserResponse(userId);
        List<CartItem> cartItems = List.of(
                buildCartItem(1L, userId, 1L, 2, new BigDecimal("29.99")),
                buildCartItem(2L, userId, 2L, 1, new BigDecimal("49.99"))
        );
        OrderResponse expectedResponse = buildOrderResponse(1L, userId);

        when(userServiceClient.getUserById(userId)).thenReturn(Mono.just(userResponse));
        when(cartItemRepository.findByUserId(userId)).thenReturn(cartItems);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(1L);
            order.setCreatedDate(LocalDateTime.now());
            return order;
        });
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(expectedResponse);

        // When
        OrderResponse result = orderService.createOrder(userId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo(1L);
        assertThat(result.getUserId()).isEqualTo(userId);
        verify(userServiceClient, times(1)).getUserById(userId);
        verify(cartItemRepository, times(1)).findByUserId(userId);
        verify(orderRepository, times(1)).save(any(Order.class));
        verify(cartItemRepository, times(1)).deleteByUserId(userId);
    }

    @Test
    @DisplayName("createOrder - user not found - throws UserNotFoundException")
    void createOrder_userNotFound_throwsException() {
        // Given
        String userId = "invalid-user";
        when(userServiceClient.getUserById(userId))
                .thenReturn(Mono.error(UserNotFoundException.withId(userId)));

        // When & Then
        assertThatThrownBy(() -> orderService.createOrder(userId))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(userId);
        verify(orderRepository, never()).save(any());
        verify(cartItemRepository, never()).deleteByUserId(any());
    }

    @Test
    @DisplayName("createOrder - empty cart - throws ResourceNotFoundException")
    void createOrder_emptyCart_throwsException() {
        // Given
        String userId = "user-1";
        UserResponse userResponse = buildUserResponse(userId);
        when(userServiceClient.getUserById(userId)).thenReturn(Mono.just(userResponse));
        when(cartItemRepository.findByUserId(userId)).thenReturn(Collections.emptyList());

        // When & Then
        assertThatThrownBy(() -> orderService.createOrder(userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cart is empty");
        verify(orderRepository, never()).save(any());
        verify(cartItemRepository, never()).deleteByUserId(any());
    }

    @Test
    @DisplayName("createOrder - verifies cart is cleared after order creation")
    void createOrder_verifiesCartCleared() {
        // Given
        String userId = "user-1";
        UserResponse userResponse = buildUserResponse(userId);
        List<CartItem> cartItems = List.of(
                buildCartItem(1L, userId, 1L, 1, new BigDecimal("10.00"))
        );

        when(userServiceClient.getUserById(userId)).thenReturn(Mono.just(userResponse));
        when(cartItemRepository.findByUserId(userId)).thenReturn(cartItems);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(1L);
            return order;
        });
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(buildOrderResponse(1L, userId));

        // When
        orderService.createOrder(userId);

        // Then
        verify(cartItemRepository, times(1)).deleteByUserId(userId);
    }

    @Test
    @DisplayName("createOrder - calculates total amount correctly")
    void createOrder_calculatesTotalCorrectly() {
        // Given
        String userId = "user-1";
        UserResponse userResponse = buildUserResponse(userId);
        List<CartItem> cartItems = List.of(
                buildCartItem(1L, userId, 1L, 2, new BigDecimal("10.00")),  // subtotal: 20.00
                buildCartItem(2L, userId, 2L, 3, new BigDecimal("15.00"))   // subtotal: 45.00
        );

        when(userServiceClient.getUserById(userId)).thenReturn(Mono.just(userResponse));
        when(cartItemRepository.findByUserId(userId)).thenReturn(cartItems);
        when(orderRepository.save(orderCaptor.capture())).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(1L);
            return order;
        });
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(buildOrderResponse(1L, userId));

        // When
        orderService.createOrder(userId);

        // Then
        Order capturedOrder = orderCaptor.getValue();
        assertThat(capturedOrder.getTotalAmount()).isEqualByComparingTo(new BigDecimal("65.00"));
        assertThat(capturedOrder.getOrderStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(capturedOrder.getOrderItems()).hasSize(2);
    }

    // === Helper methods ===

    private UserResponse buildUserResponse(String userId) {
        return UserResponse.builder()
                .userId(userId)
                .username("testuser")
                .email("test@example.com")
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

    private OrderResponse buildOrderResponse(Long orderId, String userId) {
        return OrderResponse.builder()
                .orderId(orderId)
                .userId(userId)
                .orderStatus(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("65.00"))
                .orderDate(LocalDateTime.now())
                .build();
    }
}
