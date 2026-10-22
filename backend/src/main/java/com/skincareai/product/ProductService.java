package com.skincareai.product;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.skincareai.common.PageResponse;
import com.skincareai.common.exception.ApiException;
import com.skincareai.product.dto.ProductDtos.ProductRequest;
import com.skincareai.product.dto.ProductDtos.ProductResponse;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(SkinType skinType, SkinConcern concern, ProductCategory category,
                                                String text, boolean includeInactive, Pageable pageable) {
        Specification<Product> spec = (root, query, cb) -> cb.conjunction();
        if (!includeInactive) {
            spec = spec.and(ProductRepository.isActive());
        }
        if (skinType != null) {
            spec = spec.and(ProductRepository.suitableFor(skinType));
        }
        if (concern != null) {
            spec = spec.and(ProductRepository.targets(concern));
        }
        if (category != null) {
            spec = spec.and(ProductRepository.hasCategory(category));
        }
        if (text != null && !text.isBlank()) {
            spec = spec.and(ProductRepository.nameOrBrandContains(text.trim()));
        }
        return PageResponse.of(productRepository.findAll(spec, pageable), ProductResponse::from);
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> recommendFor(SkinType skinType, Collection<SkinConcern> concerns, int limit) {
        var spec = ProductRepository.isActive().and(ProductRepository.matchesSkinProfile(skinType, concerns));
        return productRepository.findAll(spec, PageRequest.of(0, limit, Sort.by("name")))
                .map(ProductResponse::from)
                .getContent();
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = find(id);
        apply(product, request);
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        productRepository.delete(find(id));
    }

    private Product find(Long id) {
        return productRepository.findById(id).orElseThrow(() -> ApiException.notFound("Product not found"));
    }

    private static void apply(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setBrand(request.brand().trim());
        product.setCategory(request.category());
        product.setDescription(request.description());
        product.setKeyIngredients(request.keyIngredients());
        product.setImageUrl(request.imageUrl());
        product.setProductUrl(request.productUrl());
        product.setActive(request.active() == null || request.active());
        product.getSkinTypes().clear();
        product.getSkinTypes().addAll(request.skinTypes());
        product.getConcerns().clear();
        product.getConcerns().addAll(request.concerns());
    }
}
