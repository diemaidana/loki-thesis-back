package com.loki.tesis.orders.dtos;

import com.loki.tesis.orders.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponseDTO(
    UUID orderId,
    UUID buyerId,
    List<OrderItemResponseDTO> items,
    BigDecimal totalPrice,
    OrderStatus status,
    String paymentUrl,
    LocalDateTime createdAt
) {
}
