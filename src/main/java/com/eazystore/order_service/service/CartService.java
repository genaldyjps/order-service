package com.eazystore.order_service.service;

import com.eazystore.order_service.dto.CartItemRequest;
import com.eazystore.order_service.model.CartItem;

import java.util.List;

public interface CartService {

    CartItem addToCart(String userId, CartItemRequest request);

    void deleteItemFromCart(String userId, Long productId);

    List<CartItem> getCart(String userId);

    void clearCart(String userId);
}
