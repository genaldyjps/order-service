package com.eazystore.order_service.service;

import com.eazystore.order_service.dto.OrderResponse;
import com.eazystore.store_common.client.dto.ProductResponse;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(String userId);

    List<ProductResponse> searchProducts(String keyword);
}
