package com.conectavalle.backend.publication.controller;

import com.conectavalle.backend.publication.dto.*;
import com.conectavalle.backend.publication.service.PublicationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/publications")
@RequiredArgsConstructor
public class PublicationController {

    private final PublicationService publicationService;

    @GetMapping
    public PublicationPage findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String municipalityCode,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String sort) {

        CatalogCriteria criteria = CatalogCriteria.parse(
                q, categoryId, municipalityCode, minPrice, maxPrice, sort);

        return publicationService.findAllPublic(page, size, criteria, false);
    }

    @GetMapping("/{id}")
    public PublicationResponse findById(
            Authentication authentication,
            @PathVariable Long id) {

        return publicationService.findPublicById(id, isAuthenticated(authentication));
    }

    @GetMapping("/mine")
    public PublicationPage findMine(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return publicationService.findMine(
                authentication.getName(), page, size);
    }

    @GetMapping("/mine/{id}")
    public PublicationResponse findMineById(
            Authentication authentication,
            @PathVariable Long id) {

        return publicationService.findMineById(
                authentication.getName(), id);
    }

    @PostMapping
    public ResponseEntity<PublicationResponse> create(
            Authentication authentication,
            @Valid @RequestBody CreatePublicationRequest request) {

        var publication = publicationService.create(
                authentication.getName(), request);

        return ResponseEntity
                .created(URI.create(
                        "/api/v1/publications/mine/" + publication.id()))
                .body(publication);
    }

    @PutMapping("/{id}")
    public PublicationResponse update(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdatePublicationRequest request) {

        return publicationService.update(
                authentication.getName(), id, request);
    }

    @PatchMapping("/{id}/status")
    public PublicationResponse changeStatus(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody PublicationStatusRequest request) {

        return publicationService.changeStatus(
                authentication.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam Long version) {

        publicationService.archive(
                authentication.getName(), id, version);
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
