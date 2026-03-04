package com.eazystore.order_service.repository;

import com.eazystore.order_service.model.Order;
import com.eazystore.order_service.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserId(String userId);

    List<Order> findByOrderStatus(OrderStatus orderStatus);

    Optional<Order> findByIdAndUserId(Long id, String userId);
}
