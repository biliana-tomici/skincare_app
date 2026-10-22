package com.skincareai.config;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.skincareai.product.Product;
import com.skincareai.product.ProductCategory;
import com.skincareai.product.ProductRepository;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;
import com.skincareai.user.AuthProvider;
import com.skincareai.user.Role;
import com.skincareai.user.User;
import com.skincareai.user.UserRepository;

import lombok.RequiredArgsConstructor;

/** Creates the initial administrator account and a starter product catalog on an empty database. */
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createAdmin();
        if (appProperties.seed().products() && productRepository.count() == 0) {
            seedProducts();
        }
    }

    private void createAdmin() {
        AppProperties.Admin admin = appProperties.admin();
        String email = admin.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(admin.password()));
        user.setDisplayName(admin.displayName());
        user.setRole(Role.ADMIN);
        user.setProvider(AuthProvider.LOCAL);
        userRepository.save(user);
        log.info("Created initial admin account {}", email);
    }

    private void seedProducts() {
        List<Product> products = List.of(
                product("Gentle Foaming Cleanser", "CeraVe", ProductCategory.CLEANSER,
                        "Ceramides, niacinamide, hyaluronic acid",
                        Set.of(SkinType.NORMAL, SkinType.OILY, SkinType.COMBINATION), Set.of()),
                product("Hydrating Cream-to-Foam Cleanser", "CeraVe", ProductCategory.CLEANSER,
                        "Ceramides, hyaluronic acid, amino acids",
                        Set.of(SkinType.DRY, SkinType.NORMAL, SkinType.SENSITIVE), Set.of()),
                product("Effaclar Purifying Gel", "La Roche-Posay", ProductCategory.CLEANSER,
                        "Zinc PCA, thermal spring water",
                        Set.of(SkinType.OILY, SkinType.COMBINATION), Set.of(SkinConcern.ACNE)),
                product("2% BHA Liquid Exfoliant", "Paula's Choice", ProductCategory.EXFOLIANT,
                        "Salicylic acid 2%",
                        Set.of(SkinType.OILY, SkinType.COMBINATION), Set.of(SkinConcern.ACNE)),
                product("Niacinamide 10% + Zinc 1%", "The Ordinary", ProductCategory.SERUM,
                        "Niacinamide, zinc PCA",
                        Set.of(SkinType.OILY, SkinType.COMBINATION, SkinType.NORMAL),
                        Set.of(SkinConcern.ACNE, SkinConcern.HYPERPIGMENTATION, SkinConcern.REDNESS)),
                product("Azelaic Acid Suspension 10%", "The Ordinary", ProductCategory.TREATMENT,
                        "Azelaic acid 10%",
                        Set.of(SkinType.NORMAL, SkinType.OILY, SkinType.COMBINATION, SkinType.SENSITIVE),
                        Set.of(SkinConcern.REDNESS, SkinConcern.ACNE, SkinConcern.HYPERPIGMENTATION)),
                product("Cicaplast Baume B5+", "La Roche-Posay", ProductCategory.MOISTURIZER,
                        "Panthenol 5%, madecassoside",
                        Set.of(SkinType.DRY, SkinType.SENSITIVE), Set.of(SkinConcern.REDNESS)),
                product("Vitamin C Suspension 23%", "The Ordinary", ProductCategory.SERUM,
                        "Ascorbic acid 23%",
                        Set.of(SkinType.NORMAL, SkinType.OILY, SkinType.COMBINATION),
                        Set.of(SkinConcern.HYPERPIGMENTATION, SkinConcern.WRINKLES)),
                product("Retinol 0.2% in Squalane", "The Ordinary", ProductCategory.TREATMENT,
                        "Retinol 0.2%, squalane",
                        Set.of(SkinType.NORMAL, SkinType.DRY, SkinType.COMBINATION),
                        Set.of(SkinConcern.WRINKLES, SkinConcern.HYPERPIGMENTATION)),
                product("Hyaluronic Acid 2% + B5", "The Ordinary", ProductCategory.SERUM,
                        "Hyaluronic acid, panthenol",
                        Set.of(SkinType.values()), Set.of(SkinConcern.WRINKLES)),
                product("Moisturising Cream", "CeraVe", ProductCategory.MOISTURIZER,
                        "Ceramides, hyaluronic acid",
                        Set.of(SkinType.DRY, SkinType.NORMAL, SkinType.SENSITIVE), Set.of()),
                product("Oil-Free Gel Moisturizer", "Neutrogena", ProductCategory.MOISTURIZER,
                        "Hyaluronic acid, glycerin",
                        Set.of(SkinType.OILY, SkinType.COMBINATION), Set.of(SkinConcern.ACNE)),
                product("Anthelios UVMune 400 Fluid SPF50+", "La Roche-Posay", ProductCategory.SUNSCREEN,
                        "Mexoryl 400, thermal spring water",
                        Set.of(SkinType.values()), Set.of(SkinConcern.HYPERPIGMENTATION, SkinConcern.WRINKLES)),
                product("Toleriane Sensitive Fluide", "La Roche-Posay", ProductCategory.MOISTURIZER,
                        "Niacinamide, ceramide-3, glycerin",
                        Set.of(SkinType.SENSITIVE), Set.of(SkinConcern.REDNESS)));
        productRepository.saveAll(products);
        log.info("Seeded {} products", products.size());
    }

    private static Product product(String name, String brand, ProductCategory category, String ingredients,
                                   Set<SkinType> skinTypes, Set<SkinConcern> concerns) {
        Product product = new Product();
        product.setName(name);
        product.setBrand(brand);
        product.setCategory(category);
        product.setKeyIngredients(ingredients);
        product.getSkinTypes().addAll(skinTypes);
        product.getConcerns().addAll(concerns);
        return product;
    }
}
