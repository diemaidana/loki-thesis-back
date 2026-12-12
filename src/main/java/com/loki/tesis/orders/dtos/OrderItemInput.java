package com.loki.tesis.orders.dtos;

import com.loki.tesis.products.entities.Product;

import java.math.BigDecimal;

public record OrderItemInput(
        Product product,
        BigDecimal unitPrice,
        Integer amount
) {
}
