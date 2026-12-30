package com.loki.tesis.products;

import com.loki.tesis.auth.credential.entity.Credential;
import com.loki.tesis.products.dtos.request.OwnerStatusFilter;
import com.loki.tesis.products.dtos.request.ProductFilter;
import com.loki.tesis.products.dtos.request.ProductRequestDto;
import com.loki.tesis.products.dtos.response.OwnerProductResponseDto;
import com.loki.tesis.products.dtos.response.ProductCreatedResponseDto;
import com.loki.tesis.products.dtos.response.ProductDetailResponseDto;
import com.loki.tesis.products.dtos.response.ProductSummaryResponseDto;
import com.loki.tesis.products.services.ProductService;
import com.loki.tesis.shared.validation.ValidImage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductCreatedResponseDto> create(@Valid @RequestBody ProductRequestDto productRequestDto,
                                                            @AuthenticationPrincipal Credential credential) {
        ProductCreatedResponseDto productCreatedResponseDto = productService.create(productRequestDto, credential);

        return ResponseEntity.ok(productCreatedResponseDto);
    }

    @PutMapping("/{productCode}")
    public ResponseEntity<ProductCreatedResponseDto> update(@PathVariable UUID productCode,
                                                            @Valid @RequestBody ProductRequestDto request,
                                                            @AuthenticationPrincipal Credential credential) {
        return ResponseEntity.ok(productService.update(productCode, request, credential));
    }

    @GetMapping
    public ResponseEntity<Page<ProductCreatedResponseDto>> getAll(
                                                                    @Valid ProductFilter filter,
                                                                    @PageableDefault(size = 20) Pageable page) {
        return ResponseEntity.ok(productService.getAllCreated(filter, page));
    }

    @GetMapping("/published")
    public ResponseEntity<Page<ProductSummaryResponseDto>> getAllPublished(
            @Valid ProductFilter filter,
            @PageableDefault(size = 20) Pageable page) {
        return ResponseEntity.ok(productService.getAllPublished(filter, page));
    }

    @GetMapping("/unpublished")
    public ResponseEntity<Page<ProductCreatedResponseDto>> getAllUnpublished(
                                                                            @Valid ProductFilter filter,
                                                                            @PageableDefault(size = 20) Pageable page) {
        return ResponseEntity.ok(productService.getAllUnpublished(filter, page));
    }

    @GetMapping("/{productCode}")
    public ResponseEntity<ProductDetailResponseDto> getProductDetailByProductCode(@PathVariable UUID productCode) {
        return ResponseEntity.ok(productService.getProductDetailsByProductCode(productCode));
    }

    @GetMapping("/created/{productCode}")
    public ResponseEntity<ProductCreatedResponseDto> getProductCreatedByProductCode(@PathVariable UUID productCode) {
        return ResponseEntity.ok(productService.getProductCreatedByProductCode(productCode));
    }

    @DeleteMapping("/{productCode}")
    public ResponseEntity<Void> delete(@PathVariable UUID productCode,
                                       @AuthenticationPrincipal Credential credential) {
        productService.delete(productCode, credential);

        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{productCode}/uploadImages", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductSummaryResponseDto> uploadImages(@PathVariable UUID productCode, @RequestPart List<@ValidImage MultipartFile> images,
                                                                  @AuthenticationPrincipal Credential credential) {
        return ResponseEntity.ok(productService.uploadImages(productCode, images, credential));
    }

    @GetMapping("/owner")
    public ResponseEntity<Page<OwnerProductResponseDto>> getAllOwnerProducts(
            @Valid ProductFilter filter,
            @RequestParam(name = "status", required = false) OwnerStatusFilter  ownerStatusFilter,
            @PageableDefault(size = 20) Pageable page,
            @AuthenticationPrincipal Credential credential) {
        return ResponseEntity.ok(productService.getMyProducts(filter,ownerStatusFilter, page, credential));
    }

    @GetMapping("/owner/{productCode}")
    public ResponseEntity<OwnerProductResponseDto> getOwnerProductByProductCode(
                                                                @PathVariable UUID productCode,
                                                                @AuthenticationPrincipal Credential credential) {
        return ResponseEntity.ok(productService.getMyProduct(productCode, credential));
    }
}
