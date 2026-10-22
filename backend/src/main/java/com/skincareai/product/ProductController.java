package com.skincareai.product;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.skincareai.common.PageResponse;
import com.skincareai.product.dto.ProductDtos.ProductResponse;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public PageResponse<ProductResponse> search(@RequestParam(required = false) SkinType skinType,
                                                @RequestParam(required = false) SkinConcern concern,
                                                @RequestParam(required = false) ProductCategory category,
                                                @RequestParam(required = false) String q,
                                                @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC)
                                                Pageable pageable) {
        return productService.search(skinType, concern, category, q, false, pageable);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return productService.get(id);
    }
}
