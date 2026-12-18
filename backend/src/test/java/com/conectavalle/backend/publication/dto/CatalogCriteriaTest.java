package com.conectavalle.backend.publication.dto;

import com.conectavalle.backend.common.exception.RequestException;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogCriteriaTest {

    @Test
    void parsesDefaultCriteriaWhenNoParamsProvided() {
        CatalogCriteria criteria = CatalogCriteria.parse(
                null, null, null, null, null, null);

        assertThat(criteria.text()).isNull();
        assertThat(criteria.categoryId()).isNull();
        assertThat(criteria.municipalityCode()).isNull();
        assertThat(criteria.minPrice()).isNull();
        assertThat(criteria.maxPrice()).isNull();
        assertThat(criteria.sort()).isEqualTo(Sort.by(
                Sort.Order.desc("publishedAt"),
                Sort.Order.desc("id")));
    }

    @Test
    void parsesAndNormalizesValidCriteria() {
        CatalogCriteria criteria = CatalogCriteria.parse(
                "  bicicleta de ruta  ",
                3L,
                " 76001 ",
                new BigDecimal("100.00"),
                new BigDecimal("500.50"),
                "price_asc");

        assertThat(criteria.text()).isEqualTo("bicicleta de ruta");
        assertThat(criteria.categoryId()).isEqualTo(3L);
        assertThat(criteria.municipalityCode()).isEqualTo("76001");
        assertThat(criteria.minPrice()).isEqualByComparingTo("100.00");
        assertThat(criteria.maxPrice()).isEqualByComparingTo("500.50");
        assertThat(criteria.sort()).isEqualTo(Sort.by(
                Sort.Order.asc("price").nullsLast(),
                Sort.Order.desc("id")));
    }

    @Test
    void rejectsInvalidMunicipalityCode() {
        assertThatThrownBy(() -> CatalogCriteria.parse(
                null, null, "11001", null, null, null))
                .isInstanceOfSatisfying(RequestException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getMessage()).isEqualTo("El municipio no es válido.");
                });
    }

    @Test
    void rejectsInvalidCategoryId() {
        assertThatThrownBy(() -> CatalogCriteria.parse(
                null, 0L, null, null, null, null))
                .isInstanceOfSatisfying(RequestException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getMessage()).isEqualTo("La categoría no es válida.");
                });
    }

    @Test
    void rejectsMinPriceGreaterThanMaxPrice() {
        assertThatThrownBy(() -> CatalogCriteria.parse(
                null, null, null, new BigDecimal("500"), new BigDecimal("100"), null))
                .isInstanceOfSatisfying(RequestException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getMessage())
                            .isEqualTo("El precio mínimo no puede ser mayor que el máximo.");
                });
    }

    @Test
    void rejectsNegativePriceOrExcessiveScale() {
        assertThatThrownBy(() -> CatalogCriteria.parse(
                null, null, null, new BigDecimal("-1"), null, null))
                .isInstanceOf(RequestException.class);

        assertThatThrownBy(() -> CatalogCriteria.parse(
                null, null, null, null, new BigDecimal("10.123"), null))
                .isInstanceOf(RequestException.class);
    }

    @Test
    void rejectsSearchQueryExceeding100CodePoints() {
        String longQuery = "a".repeat(101);

        assertThatThrownBy(() -> CatalogCriteria.parse(
                longQuery, null, null, null, null, null))
                .isInstanceOfSatisfying(RequestException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getMessage()).isEqualTo("La búsqueda admite hasta 100 caracteres.");
                });
    }

    @Test
    void rejectsUnknownSortOption() {
        assertThatThrownBy(() -> CatalogCriteria.parse(
                null, null, null, null, null, "invalid_sort"))
                .isInstanceOfSatisfying(RequestException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(ex.getMessage()).isEqualTo("El orden solicitado no es válido.");
                });
    }
}
