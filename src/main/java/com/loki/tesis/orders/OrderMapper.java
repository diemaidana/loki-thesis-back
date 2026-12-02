package com.loki.tesis.orders;

import com.loki.tesis.orders.dtos.OrderItemResponseDTO;
import com.loki.tesis.orders.dtos.OrderResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {
    @Mapping(source = "buyer.uuid", target = "buyerId")
    OrderResponseDTO toOrderResponseDTO(OrderEntity order);

    @Mapping(source = "product.productCode", target = "productId")
    @Mapping(source = "product.title", target = "productTitle")
    OrderItemResponseDTO toOrderItemResponseDTO(OrderItemEntity item);
}
