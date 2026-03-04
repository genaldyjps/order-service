package com.eazystore.order_service.service.impl;

import com.eazystore.order_service.dto.CartItemRequest;
import com.eazystore.order_service.mapper.CartItemMapper;
import com.eazystore.order_service.model.CartItem;
import com.eazystore.order_service.repository.CartItemRepository;
import com.eazystore.order_service.service.CartService;
import com.eazystore.store_common.client.ProductServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CartServiceImpl implements CartService {

    private final CartItemRepository cartItemRepository;
    private final CartItemMapper cartItemMapper;
    private final ProductServiceClient productServiceClient;

    @Override
    public CartItem addToCart(String userId, CartItemRequest request) {
        log.debug("Adding product {} to cart for user {}", request.getProductId(), userId);

        // Validate product exists via product-service
        productServiceClient.getProductById(request.getProductId()).block();

        Optional<CartItem> existingItem = cartItemRepository
                .findByUserIdAndProductId(userId, request.getProductId());

        if (existingItem.isPresent()) {
            CartItem cartItem = existingItem.get();
            cartItem.setQuantity(request.getQuantity());
            cartItem.setPrice(request.getPrice());
            log.info("Updated cart item for user {} product {}", userId, request.getProductId());
            return cartItemRepository.save(cartItem);
        }

        CartItem cartItem = cartItemMapper.toCartItem(request, userId);
        log.info("Added new cart item for user {} product {}", userId, request.getProductId());
        return cartItemRepository.save(cartItem);
    }

    @Override
    public void deleteItemFromCart(String userId, Long productId) {
        log.debug("Deleting product {} from cart for user {}", productId, userId);
        cartItemRepository.deleteByUserIdAndProductId(userId, productId);
        log.info("Deleted cart item for user {} product {}", userId, productId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CartItem> getCart(String userId) {
        log.debug("Fetching cart for user {}", userId);
        return cartItemRepository.findByUserId(userId);
    }

    @Override
    public void clearCart(String userId) {
        log.debug("Clearing cart for user {}", userId);
        cartItemRepository.deleteByUserId(userId);
        log.info("Cleared cart for user {}", userId);
    }
}
