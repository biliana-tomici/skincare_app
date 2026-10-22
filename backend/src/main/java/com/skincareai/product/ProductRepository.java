package com.skincareai.product;

import java.util.Collection;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;

import jakarta.persistence.criteria.JoinType;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    static Specification<Product> isActive() {
        return (root, query, cb) -> cb.isTrue(root.get("active"));
    }

    static Specification<Product> hasCategory(ProductCategory category) {
        return (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    static Specification<Product> suitableFor(SkinType skinType) {
        return (root, query, cb) -> {
            query.distinct(true);
            return cb.equal(root.join("skinTypes", JoinType.LEFT), skinType);
        };
    }

    static Specification<Product> targets(SkinConcern concern) {
        return (root, query, cb) -> {
            query.distinct(true);
            return cb.equal(root.join("concerns", JoinType.LEFT), concern);
        };
    }

    static Specification<Product> matchesSkinProfile(SkinType skinType, Collection<SkinConcern> concerns) {
        return (root, query, cb) -> {
            query.distinct(true);
            var bySkinType = cb.equal(root.join("skinTypes", JoinType.LEFT), skinType);
            if (concerns.isEmpty()) {
                return bySkinType;
            }
            return cb.or(bySkinType, root.join("concerns", JoinType.LEFT).in(concerns));
        };
    }

    static Specification<Product> nameOrBrandContains(String text) {
        String pattern = "%" + text.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern),
                cb.like(cb.lower(root.get("brand")), pattern));
    }
}
