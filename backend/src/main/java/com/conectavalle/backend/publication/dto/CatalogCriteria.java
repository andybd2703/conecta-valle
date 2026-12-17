package com.conectavalle.backend.publication.dto;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import com.conectavalle.backend.common.exception.RequestException;

public record CatalogCriteria(
        String text,
        Long categoryId,
        String municipalityCode,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Sort sort) {

    public static CatalogCriteria parse(
            String q,
            Long categoryId,
            String municipalityCode,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String sort) {

        String text = normalizeText(q);

        if (categoryId != null && categoryId < 1) {
            throw invalid("La categoría no es válida.");
        }

        String code = null;

        if (municipalityCode != null && !municipalityCode.isBlank()) {
            code = municipalityCode.strip();

            if (!code.matches("76[0-9]{3}")) {
                throw invalid("El municipio no es válido.");
            }
        }

        validatePrice(minPrice, "mínimo");
        validatePrice(maxPrice, "máximo");

        if (minPrice != null
                && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {
            throw invalid("El precio mínimo no puede ser mayor que el máximo.");
        }

        return new CatalogCriteria(
                text,
                categoryId,
                code,
                minPrice,
                maxPrice,
                parseSort(sort));
    }

    private static String normalizeText(String q) {

        if (q == null || q.isBlank()) {
            return null;
        }

        String text = q.strip();

        if (text.codePointCount(0, text.length()) > 100) {
            throw invalid("La búsqueda admite hasta 100 caracteres.");
        }

        return text;
    }

    private static void validatePrice(BigDecimal price, String label) {

        if (price == null) {
            return;
        }

        if (price.signum() < 0 || price.scale() > 2) {
            throw invalid("El precio " + label + " no es válido.");
        }
    }

    private static Sort parseSort(String sort) {

        String key = sort == null || sort.isBlank()
                ? "recent"
                : sort.strip().toLowerCase(Locale.ROOT);

        return switch (key) {
            case "recent" -> Sort.by(
                    Sort.Order.desc("publishedAt"),
                    Sort.Order.desc("id"));
            case "price_asc" -> Sort.by(
                    Sort.Order.asc("price").nullsLast(),
                    Sort.Order.desc("id"));
            case "price_desc" -> Sort.by(
                    Sort.Order.desc("price").nullsLast(),
                    Sort.Order.desc("id"));
            default -> throw invalid("El orden solicitado no es válido.");
        };
    }

    private static RequestException invalid(String message) {
        return new RequestException(HttpStatus.BAD_REQUEST, message);
    }
}
