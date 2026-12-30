package com.loki.tesis.products.dtos.request;

import com.loki.tesis.products.ProductStatus;

public enum OwnerStatusFilter {
    PUBLISHED,
    UNPUBLISHED;

    public ProductStatus toProductStatus() {
        return ProductStatus.valueOf(this.name());
    }
}
