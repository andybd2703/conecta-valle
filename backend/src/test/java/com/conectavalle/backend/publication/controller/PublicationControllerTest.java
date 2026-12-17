package com.conectavalle.backend.publication.controller;

import com.conectavalle.backend.publication.dto.CatalogCriteria;
import com.conectavalle.backend.publication.dto.PublicationImageContent;
import com.conectavalle.backend.publication.dto.PublicationPage;
import com.conectavalle.backend.publication.dto.PublicationResponse;
import com.conectavalle.backend.publication.entity.PublicationStatus;
import com.conectavalle.backend.publication.service.PublicationImageService;
import com.conectavalle.backend.publication.service.PublicationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublicationService publicationService;

    @MockitoBean
    private PublicationImageService publicationImageService;

    @Test
    void listsPublicCatalogWithoutQueryParamsAndWithoutPii() throws Exception {
        PublicationPage page = new PublicationPage(
                List.of(sampleResponse(false)),
                0,
                20,
                1,
                1,
                true,
                true);

        when(publicationService.findAllPublic(
                eq(0), eq(20), any(CatalogCriteria.class), eq(false)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/publications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].ownerId").value(5))
                .andExpect(jsonPath("$.content[0].ownerName").value("Carlos"))
                .andExpect(jsonPath("$.content[0].ownerPhone").value(nullValue()))
                .andExpect(jsonPath("$.content[0].ownerWhatsapp").value(nullValue()));

        verify(publicationService).findAllPublic(
                eq(0), eq(20), any(CatalogCriteria.class), eq(false));
    }

    @Test
    void listsPublicCatalogWithValidFilters() throws Exception {
        CatalogCriteria expected = CatalogCriteria.parse(
                "cafe",
                2L,
                "76001",
                new BigDecimal("10000"),
                new BigDecimal("50000"),
                "price_asc");

        when(publicationService.findAllPublic(0, 10, expected, false))
                .thenReturn(new PublicationPage(List.of(), 0, 10, 0, 0, true, true));

        mockMvc.perform(get("/api/v1/publications")
                .param("page", "0")
                .param("size", "10")
                .param("q", "cafe")
                .param("categoryId", "2")
                .param("municipalityCode", "76001")
                .param("minPrice", "10000")
                .param("maxPrice", "50000")
                .param("sort", "price_asc"))
                .andExpect(status().isOk());

        verify(publicationService).findAllPublic(0, 10, expected, false);
    }

    @Test
    void rejectsInvalidCatalogFiltersWithBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/publications")
                .param("municipalityCode", "99999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El municipio no es válido."));

        verifyNoInteractions(publicationService);
    }

    @Test
    void omitsContactInfoInPublicDetailForAnonymousUserAndExposesForAuthenticatedUser() throws Exception {
        when(publicationService.findPublicById(10L, false))
                .thenReturn(sampleResponse(false));
        when(publicationService.findPublicById(10L, true))
                .thenReturn(sampleResponse(true));

        mockMvc.perform(get("/api/v1/publications/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerName").value("Carlos"))
                .andExpect(jsonPath("$.ownerPhone").value(nullValue()))
                .andExpect(jsonPath("$.ownerWhatsapp").value(nullValue()));

        mockMvc.perform(get("/api/v1/publications/10")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerPhone").value("3151234567"))
                .andExpect(jsonPath("$.ownerWhatsapp").value("3157654321"));
    }

    @Test
    void requiresVersionWhenUpdatingPublication() throws Exception {
        String bodyWithoutVersion = """
                {
                  "title": "Cafetera industrial",
                  "description": "Cafetera de dos grupos en perfecto estado de funcionamiento.",
                  "price": 2500000.00,
                  "categoryId": 1,
                  "municipalityCode": "76001"
                }
                """;

        mockMvc.perform(put("/api/v1/publications/10")
                .with(csrf())
                .with(jwt()
                        .jwt(jwt -> jwt.subject("carlos@conectavalle.example"))
                        .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bodyWithoutVersion))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.version").exists());

        verifyNoInteractions(publicationService);
    }

    @Test
    void appliesPublicCacheControlOnlyToPublicImageDownloads() throws Exception {
        byte[] imageBytes = new byte[] { 1, 2, 3, 4 };

        when(publicationImageService.downloadPublic(10L, 1L))
                .thenReturn(new PublicationImageContent(imageBytes, "image/png"));
        when(publicationImageService.downloadMine("carlos@conectavalle.example", 10L, 1L))
                .thenReturn(new PublicationImageContent(imageBytes, "image/png"));

        mockMvc.perform(get("/api/v1/publications/10/images/1"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("max-age=86400")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("public")));

        mockMvc.perform(get("/api/v1/publications/mine/10/images/1")
                .with(jwt()
                        .jwt(jwt -> jwt.subject("carlos@conectavalle.example"))
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")));
    }

    private PublicationResponse sampleResponse(boolean includeContact) {
        return new PublicationResponse(
                10L,
                "Café especial del Valle",
                "Grano seleccionado cultivado en Sevilla.",
                new BigDecimal("35000.00"),
                PublicationStatus.PUBLISHED,
                1L,
                "Alimentos",
                "76736",
                "Sevilla",
                5L,
                "Carlos",
                includeContact ? "3151234567" : null,
                includeContact ? "3157654321" : null,
                Instant.parse("2026-12-01T12:00:00Z"),
                Instant.parse("2026-12-01T11:00:00Z"),
                Instant.parse("2026-12-01T12:00:00Z"),
                0L);
    }
}
