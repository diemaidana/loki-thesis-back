package com.loki.tesis.products.services;

import com.loki.tesis.auth.credential.entity.Credential;
import com.loki.tesis.auth.credential.service.CredentialService;
import com.loki.tesis.auth.exception.EmailNotVerifiedException;
import com.loki.tesis.auth.exception.ForbiddenException;
import com.loki.tesis.categories.CategoryEntity;
import com.loki.tesis.categories.CategoryRepository;
import com.loki.tesis.products.ProductMapper;
import com.loki.tesis.products.ProductRepository;
import com.loki.tesis.products.ProductSpecification;
import com.loki.tesis.products.ProductStatus;
import com.loki.tesis.products.dtos.request.OwnerStatusFilter;
import com.loki.tesis.products.dtos.request.ProductFilter;
import com.loki.tesis.products.dtos.request.ProductRequestDto;
import com.loki.tesis.products.dtos.response.OwnerProductResponseDto;
import com.loki.tesis.products.dtos.response.ProductCreatedResponseDto;
import com.loki.tesis.products.dtos.response.ProductDetailResponseDto;
import com.loki.tesis.products.dtos.response.ProductSummaryResponseDto;
import com.loki.tesis.products.entities.Product;
import com.loki.tesis.products.exception.ResourceNotFoundException;
import com.loki.tesis.user.entity.User;
import com.loki.tesis.user.repository.UserRepository;
import com.loki.tesis.user.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    private final CategoryRepository categoryRepository;
    private final ProductImageService productImageService;
    private final UserRepository userRepository;

    private final UserService userService;
    private final CredentialService credentialService;

    @Transactional
    public ProductCreatedResponseDto create(ProductRequestDto productRequestDto, Credential credential) {

        User seller = credential.getUser();

        validateSellerEmailVerified(seller);

        Set<CategoryEntity> categories = getCategories(productRequestDto.categories());

        validateCategories(categories, productRequestDto.categories());

        Product product = productMapper.toEntity(productRequestDto);
        product.setCategories(categories);
        product.setSeller(seller);

        return productMapper.toProductCreatedDto(productRepository.save(product));
    }

    private void validateCategories(Set<CategoryEntity> categoriesFound, Set<UUID> categoriesRequest) {
        if (categoriesFound.size() != categoriesRequest.size())
            throw new IllegalArgumentException("One or more categories do not exist.");
    }

    private Set<CategoryEntity> getCategories(Set<UUID> categories) {
        return new HashSet<>(
                categoryRepository.findAllByCategoryCodeIn(categories)
        );
    }

    @Transactional
    public ProductCreatedResponseDto update(UUID productCode, ProductRequestDto request, Credential credential) {

        Product product = getProductEntity(productCode);
        ensureCallerIsSeller(credential, product.getSeller());
        validateSellerEmailVerified(credential.getUser());
        productMapper.updateEntity(request, product);

        Set<CategoryEntity> categories = getCategories(request.categories());
        validateCategories(categories, request.categories());

        product.getCategories().clear();
        product.getCategories().addAll(categories);

        return productMapper.toProductCreatedDto(product);
    }

    public Page<ProductSummaryResponseDto> getAllPublished(ProductFilter filter,
                                                           Pageable page) {

        Specification<Product> specification = getSpecificationFilter(filter, ProductStatus.PUBLISHED);

        return productRepository.findAll(specification, page)
                .map(
                        product -> productMapper.toProductSummaryDto(product, product.getCoverImage())
                );
    }

    public ProductDetailResponseDto getProductDetailsByProductCode(UUID productCode) {
        Product product = findByProductCodeAndStatus(productCode, ProductStatus.PUBLISHED);
        List<String> imagesUrl = product.getImagesPublicId();
        return productMapper.toProductDetailDto(product, imagesUrl);
    }

    public ProductCreatedResponseDto getProductCreatedByProductCode(UUID productCode) {
        return productMapper.toProductCreatedDto(getProductEntity(productCode));
    }

    public ProductSummaryResponseDto getProductPublishByCode(UUID productCode) {
        Product product = getProductEntity(productCode);
        String imageUrl = product.getCoverImage();
        return productMapper.toProductSummaryDto(product, imageUrl);
    }

    private Product getProductEntity(UUID productCode) {
        return productRepository.findByProductCode(productCode)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    }

    @Transactional
    public void delete(UUID productCode, Credential credential) {

        Product product = getProductEntity(productCode);
        ensureCallerIsSeller(credential, product.getSeller()); // Verifico que el email coincida.
        validateSellerEmailVerified(credential.getUser());

        if (product.getStatus().equals(ProductStatus.DELETED))
            throw new IllegalArgumentException("Product is already deleted.");

        product.setStatus(ProductStatus.DELETED);
    }

    @Transactional
    public ProductSummaryResponseDto uploadImages(UUID productCode, List<MultipartFile> images, Credential credential) {

        Product product = getProductEntity(productCode);
        ensureCallerIsSeller(credential, product.getSeller()); // Verifico que el email coincida.
        validateSellerEmailVerified(credential.getUser());

        if (images.isEmpty() || images.size() > 5)
            throw new IllegalArgumentException("At least one image must be provided.");

        productImageService.addImages(product, images);

        product.publish();

        return productMapper.toProductSummaryDto(product, product.getCoverImage());
    }

    public List<ProductSummaryResponseDto> getProductsBySellerUuid(UUID sellerUuid) {
        return productRepository.findBySeller_Uuid(sellerUuid)
                .stream()
                .map(p -> productMapper.toProductSummaryDto(p, p.getCoverImage()))
                .toList();
    }


    public Page<ProductCreatedResponseDto> getAllUnpublished(ProductFilter filter,
                                                             Pageable page) {

        Specification<Product> specification = getSpecificationFilter(filter, ProductStatus.UNPUBLISHED);

        return productRepository.findAll(specification, page)
                .map(productMapper::toProductCreatedDto);
    }

    public Page<ProductCreatedResponseDto> getAllCreated(ProductFilter filter,
                                                         Pageable page) {

        Specification<Product> specification = getSpecificationFilter(filter, null);

        return productRepository.findAll(specification, page)
                .map(productMapper::toProductCreatedDto);
    }

    // Productos del vendedor logueado
    public Page<OwnerProductResponseDto> getMyProducts(ProductFilter filter,
                                                       OwnerStatusFilter status,
                                                       Pageable page,
                                                       Credential credential) {

        Specification<Product> specification = Specification.allOf(
                ProductSpecification.hasSeller(credential.getUser().getUuid()),
                getOwnerStatusSpecification(status),
                getSpecificationFilter(filter, null)
        );

        return productRepository.findAll(specification, page)
                .map(
                        product -> productMapper.toOwnerProductDto(product, product.getCoverImage())
                );
    }

    // Detalle de un producto propio
    public OwnerProductResponseDto getMyProduct(UUID productCode, Credential credential) {
        Product product = getOwnedProductEntity(productCode, credential);
        return productMapper.toOwnerProductDto(product, product.getCoverImage());
    }

    // Metodos privados

    /*
        private Specification<Product> getSpecificationFilter(String title,
                                                              List<UUID> categoryCodes,
                                                              BigDecimal minPrice,
                                                              BigDecimal maxPrice) {
            return Specification.allOf(
                    ProductSpecification.titleContains(title),
                    ProductSpecification.hasCategories(categoryCodes),
                    ProductSpecification.priceBetween(minPrice, maxPrice)
            );
        }
     */
    private Specification<Product> getSpecificationFilter(ProductFilter filter, ProductStatus status) {
        return Specification.allOf(
                ProductSpecification.hasStatus(status),
                ProductSpecification.titleContains(filter.title()),
                ProductSpecification.hasCategories(filter.categoryCodes()),
                ProductSpecification.priceBetween(filter.minPrice(), filter.maxPrice())
        );
    }

    // Verifico que el usuario tenga el email verificado.
    private void validateSellerEmailVerified(User seller) {
        if (!credentialService.isEmailVerifiedForUser(seller.getId())) {
            throw new EmailNotVerifiedException("Seller's email must be verified.");
        }
    }

    // Verifico que el email de la credencial y producto sean el mismo.
    private void ensureCallerIsSeller(Credential caller, User seller) {
        if (!(Objects.equals(caller.getUser().getUuid(), seller.getUuid()))) {
            throw new ForbiddenException("You don't have permission to modify this product.\"");
        }
    }

    private Product findByProductCodeAndStatus(UUID productCode, ProductStatus status) {
        return productRepository.findByProductCodeAndStatus(productCode, status).orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    }

    // Sin status → todos menos DELETED. Con status → sólo ese.
    private Specification<Product> getOwnerStatusSpecification(OwnerStatusFilter status) {
        if (status == null) return ProductSpecification.isNotDeleted();
        return ProductSpecification.hasStatus(status.toProductStatus());
    }

    // Busca un producto del vendedor logueado (no eliminado).
    // Ajeno, eliminado o inexistente → mismo 404, para no revelar qué códigos existen.
    private Product getOwnedProductEntity(UUID productCode, Credential credential) {
        Specification<Product> specification = Specification.allOf(
                ProductSpecification.hasProductCode(productCode),
                ProductSpecification.hasSeller(credential.getUser().getUuid()),
                ProductSpecification.isNotDeleted()
        );

        return productRepository.findOne(specification)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    }
}