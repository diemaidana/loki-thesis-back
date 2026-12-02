package com.loki.tesis.orders.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponseDTO(
        UUID productId,
        String productTitle,
        BigDecimal unitPrice,
        Integer amount
) {
}
