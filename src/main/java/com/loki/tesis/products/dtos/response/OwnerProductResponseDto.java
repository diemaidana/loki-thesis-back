package com.loki.tesis.products.dtos.response;

import com.loki.tesis.products.ProductStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OwnerProductResponseDto(
        UUID productCode,
        String title,
        String description,
        BigDecimal price,
        BigDecimal priceMin,
        Integer stock,
        ProductStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String coverImageUrl
) {
}
