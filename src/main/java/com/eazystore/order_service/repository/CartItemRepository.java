package com.eazystore.order_service.repository;

import com.eazystore.order_service.model.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserId(String userId);

    Optional<CartItem> findByUserIdAndProductId(String userId, Long productId);

    @Modifying
    @Transactional
    void deleteByUserIdAndProductId(String userId, Long productId);

    @Modifying
    @Transactional
    void deleteByUserId(String userId);
}
