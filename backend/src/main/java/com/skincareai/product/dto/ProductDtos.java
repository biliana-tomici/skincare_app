package com.skincareai.product.dto;

import java.util.Set;

import org.hibernate.validator.constraints.URL;

import com.skincareai.product.Product;
import com.skincareai.product.ProductCategory;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductResponse(Long id, String name, String brand, ProductCategory category, String description,
                                  String keyIngredients, String imageUrl, String productUrl, boolean active,
                                  Set<SkinType> skinTypes, Set<SkinConcern> concerns) {

        public static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getName(), p.getBrand(), p.getCategory(), p.getDescription(),
                    p.getKeyIngredients(), p.getImageUrl(), p.getProductUrl(), p.isActive(),
                    Set.copyOf(p.getSkinTypes()), Set.copyOf(p.getConcerns()));
        }
    }

    public record ProductRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 100) String brand,
            @NotNull ProductCategory category,
            @Size(max = 2000) String description,
            @Size(max = 1000) String keyIngredients,
            @URL @Size(max = 1000) String imageUrl,
            @URL @Size(max = 1000) String productUrl,
            Boolean active,
            @NotNull Set<SkinType> skinTypes,
            @NotNull Set<SkinConcern> concerns) {
    }
}
