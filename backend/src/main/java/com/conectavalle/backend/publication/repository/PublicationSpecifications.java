package com.conectavalle.backend.publication.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.conectavalle.backend.common.search.TextPatterns;
import com.conectavalle.backend.publication.dto.CatalogCriteria;
import com.conectavalle.backend.publication.entity.Publication;
import com.conectavalle.backend.publication.entity.PublicationStatus;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

public final class PublicationSpecifications {

    private PublicationSpecifications() {
    }

    public static Specification<Publication> publicCatalog(CatalogCriteria criteria) {

        return (root, query, builder) -> {

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(builder.equal(
                    root.get("status"),
                    PublicationStatus.PUBLISHED));

            addFilters(root, builder, predicates, criteria);

            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    public static Specification<Publication> adminCatalog(
            PublicationStatus status,
            String text) {

        return (root, query, builder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }

            if (text != null) {
                predicates.add(textMatch(root, builder, text));
            }

            if (predicates.isEmpty()) {
                return builder.conjunction();
            }

            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static void addFilters(
            Root<Publication> root,
            CriteriaBuilder builder,
            List<Predicate> predicates,
            CatalogCriteria criteria) {

        if (criteria.text() != null) {

            Join<?, ?> category = root.join("category");
            Join<?, ?> municipality = root.join("municipality");

            if (criteria.categoryId() != null) {
                predicates.add(builder.equal(
                        category.get("id"),
                        criteria.categoryId()));
            }

            if (criteria.municipalityCode() != null) {
                predicates.add(builder.equal(
                        municipality.get("code"),
                        criteria.municipalityCode()));
            }

            predicates.add(textMatch(root, category, municipality, builder, criteria.text()));

        } else {

            if (criteria.categoryId() != null) {
                predicates.add(builder.equal(
                        root.get("category").get("id"),
                        criteria.categoryId()));
            }

            if (criteria.municipalityCode() != null) {
                predicates.add(builder.equal(
                        root.get("municipality").get("code"),
                        criteria.municipalityCode()));
            }
        }

        if (criteria.minPrice() != null) {
            predicates.add(builder.greaterThanOrEqualTo(
                    root.get("price"),
                    criteria.minPrice()));
        }

        if (criteria.maxPrice() != null) {
            predicates.add(builder.lessThanOrEqualTo(
                    root.get("price"),
                    criteria.maxPrice()));
        }
    }

    private static Predicate textMatch(
            Root<Publication> root,
            CriteriaBuilder builder,
            String text) {

        return textMatch(
                root,
                root.join("category"),
                root.join("municipality"),
                builder,
                text);
    }

    private static Predicate textMatch(
            Root<Publication> root,
            Join<?, ?> category,
            Join<?, ?> municipality,
            CriteriaBuilder builder,
            String text) {

        String pattern = TextPatterns.contains(text);
        char escape = '\\';

        return builder.or(
                builder.like(
                        builder.lower(root.get("title")),
                        pattern,
                        escape),
                builder.like(
                        builder.lower(root.get("description")),
                        pattern,
                        escape),
                builder.like(
                        builder.lower(category.get("name")),
                        pattern,
                        escape),
                builder.like(
                        builder.lower(municipality.get("name")),
                        pattern,
                        escape));
    }
}
