package com.eazystore.order_service.mapper;

import com.eazystore.order_service.dto.CartItemRequest;
import com.eazystore.order_service.model.CartItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CartItemMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userId", ignore = true)
    CartItem toCartItem(CartItemRequest request);

    default CartItem toCartItem(CartItemRequest request, String userId) {
        CartItem cartItem = toCartItem(request);
        cartItem.setUserId(userId);
        return cartItem;
    }
}
