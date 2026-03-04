package com.eazystore.order_service.mapper;

import com.eazystore.order_service.dto.OrderItemDTO;
import com.eazystore.order_service.dto.OrderResponse;
import com.eazystore.order_service.model.Order;
import com.eazystore.order_service.model.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrderMapper {

    @Mapping(source = "id", target = "orderId")
    @Mapping(source = "createdDate", target = "orderDate")
    OrderResponse toOrderResponse(Order order);

    List<OrderItemDTO> toOrderItemDTOList(List<OrderItem> orderItems);

    OrderItemDTO toOrderItemDTO(OrderItem orderItem);
}
