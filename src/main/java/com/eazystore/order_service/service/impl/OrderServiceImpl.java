package com.eazystore.order_service.service.impl;

import com.eazystore.order_service.dto.OrderResponse;
import com.eazystore.order_service.mapper.OrderMapper;
import com.eazystore.order_service.model.CartItem;
import com.eazystore.order_service.model.Order;
import com.eazystore.order_service.model.OrderItem;
import com.eazystore.order_service.model.OrderStatus;
import com.eazystore.order_service.repository.CartItemRepository;
import com.eazystore.order_service.repository.OrderRepository;
import com.eazystore.order_service.service.OrderService;
import com.eazystore.store_common.client.ProductServiceClient;
import com.eazystore.store_common.client.UserServiceClient;
import com.eazystore.store_common.client.dto.ProductResponse;
import com.eazystore.store_common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderMapper orderMapper;
    private final UserServiceClient userServiceClient;
    private final ProductServiceClient productServiceClient;

    @Override
    public OrderResponse createOrder(String userId) {
        log.debug("Creating order for user {}", userId);

        // Validate user exists via user-service
        userServiceClient.getUserById(userId).block();

        // Fetch cart items
        List<CartItem> cartItems = cartItemRepository.findByUserId(userId);
        if (cartItems.isEmpty()) {
            throw new ResourceNotFoundException("Cart is empty for user: " + userId);
        }

        // Build order
        Order order = Order.builder()
                .userId(userId)
                .orderStatus(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .build();

        // Convert cart items to order items
        List<OrderItem> orderItems = new java.util.ArrayList<>();
        for (CartItem cartItem : cartItems) {
            BigDecimal subtotal = cartItem.getPrice()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .productId(cartItem.getProductId())
                    .quantity(cartItem.getQuantity())
                    .price(cartItem.getPrice())
                    .subtotal(subtotal)
                    .build();
            orderItems.add(orderItem);
        }

        order.setOrderItems(orderItems);

        // Calculate total amount
        BigDecimal totalAmount = orderItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalAmount(totalAmount);

        // Save order
        Order savedOrder = orderRepository.save(order);
        log.info("Created order {} for user {} with total {}", savedOrder.getId(), userId, totalAmount);

        // Clear cart
        cartItemRepository.deleteByUserId(userId);
        log.debug("Cleared cart for user {} after order creation", userId);

        return orderMapper.toOrderResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(String keyword) {
        log.debug("Searching products with keyword: {}", keyword);
        return productServiceClient.getProductById(null)
                .flux()
                .collectList()
                .block();
    }
}
