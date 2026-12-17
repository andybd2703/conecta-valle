package com.conectavalle.backend.publication.service;

import com.conectavalle.backend.publication.dto.*;
import com.conectavalle.backend.publication.entity.*;
import com.conectavalle.backend.publication.exception.PublicationException;
import com.conectavalle.backend.publication.mapper.PublicationMapper;
import com.conectavalle.backend.publication.repository.PublicationRepository;
import com.conectavalle.backend.publication.repository.PublicationSpecifications;
import com.conectavalle.backend.category.repository.CategoryRepository;
import com.conectavalle.backend.municipality.repository.MunicipalityRepository;
import com.conectavalle.backend.user.entity.User;
import com.conectavalle.backend.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicationService {

    private final PublicationRepository publicationRepository;
    private final CategoryRepository categoryRepository;
    private final MunicipalityRepository municipalityRepository;
    private final UserRepository userRepository;
    private final PublicationMapper publicationMapper;

    public PublicationPage findAllPublic(
            int page,
            int size,
            CatalogCriteria criteria) {

        return findAllPublic(page, size, criteria, false);
    }

    public PublicationPage findAllPublic(
            int page,
            int size,
            CatalogCriteria criteria,
            boolean includeContact) {

        return PublicationPage.from(
                publicationRepository
                        .findAll(
                                PublicationSpecifications.publicCatalog(criteria),
                                pagination(page, size, criteria.sort()))
                        .map(publication -> publicationMapper.toResponse(publication, includeContact)));
    }

    public PublicationPage findForAdmin(
            int page,
            int size,
            PublicationStatus status,
            String text) {

        return PublicationPage.from(
                publicationRepository
                        .findAll(
                                PublicationSpecifications.adminCatalog(status, text),
                                pagination(
                                        page,
                                        size,
                                        Sort.by(
                                                Sort.Order.desc("createdAt"),
                                                Sort.Order.desc("id"))))
                        .map(publication -> publicationMapper.toResponse(publication)));
    }

    public PublicationResponse findPublicById(Long id) {

        return findPublicById(id, false);
    }

    public PublicationResponse findPublicById(Long id, boolean includeContact) {

        return publicationRepository
                .findByIdAndStatus(id, PublicationStatus.PUBLISHED)
                .map(publication -> publicationMapper.toResponse(publication, includeContact))
                .orElseThrow(() -> notFound());
    }

    public PublicationPage findMine(String email, int page, int size) {

        User owner = currentUser(email);

        return PublicationPage.from(
                publicationRepository
                        .findAllByOwnerId(
                                owner.getId(),
                                pagination(page, size, "createdAt"))
                        .map(publication -> publicationMapper.toResponse(publication)));
    }

    public PublicationResponse findMineById(String email, Long id) {

        return publicationMapper.toResponse(
                ownedPublication(email, id));
    }

    @Transactional
    public PublicationResponse create(
            String email,
            CreatePublicationRequest request) {

        Publication publication = new Publication();

        publication.setOwner(currentUser(email));
        publication.setStatus(PublicationStatus.DRAFT);

        applyFields(
                publication,
                request.title(),
                request.description(),
                request.price(),
                request.categoryId(),
                request.municipalityCode());

        return publicationMapper.toResponse(
                publicationRepository.saveAndFlush(publication));
    }

    @Transactional
    public PublicationResponse update(
            String email,
            Long id,
            UpdatePublicationRequest request) {

        Publication publication = ownedPublication(email, id);

        validateVersion(publication, request.version());

        if (publication.getStatus() == PublicationStatus.ARCHIVED ||
                publication.getStatus() == PublicationStatus.CLOSED) {

            throw new PublicationException(
                    HttpStatus.CONFLICT,
                    "No se puede editar una publicación cerrada o archivada.");
        }

        applyFields(
                publication,
                request.title(),
                request.description(),
                request.price(),
                request.categoryId(),
                request.municipalityCode());

        return publicationMapper.toResponse(
                publicationRepository.saveAndFlush(publication));
    }

    @Transactional
    public PublicationResponse changeStatus(
            String email,
            Long id,
            PublicationStatusRequest request) {

        Publication publication = ownedPublication(email, id);

        validateVersion(publication, request.version());

        PublicationStatus current = publication.getStatus();
        PublicationStatus target = request.status();

        if (!canTransition(current, target)) {
            throw new PublicationException(
                    HttpStatus.CONFLICT,
                    "No se permite el cambio de estado solicitado.");
        }

        if (target == PublicationStatus.PUBLISHED) {

            categoryRepository
                    .findByIdAndActiveTrue(publication.getCategory().getId())
                    .orElseThrow(() -> new PublicationException(
                            HttpStatus.CONFLICT,
                            "La categoría ya no está disponible."));

            municipalityRepository
                    .findByCodeAndActiveTrue(publication.getMunicipality().getCode())
                    .orElseThrow(() -> new PublicationException(
                            HttpStatus.CONFLICT,
                            "El municipio ya no está disponible."));

            if (publication.getPublishedAt() == null) {
                publication.setPublishedAt(Instant.now());
            }
        }

        publication.setStatus(target);

        return publicationMapper.toResponse(
                publicationRepository.saveAndFlush(publication));
    }

    @Transactional
    public PublicationResponse moderate(
            Long id,
            PublicationStatusRequest request) {

        Publication publication = publicationRepository
                .findByIdForUpdate(id)
                .orElseThrow(this::notFound);

        validateVersion(publication, request.version());

        PublicationStatus current = publication.getStatus();
        PublicationStatus target = request.status();

        if (current == target) {
            return publicationMapper.toResponse(publication);
        }

        if (!adminCanTransition(current, target)) {
            throw new PublicationException(
                    HttpStatus.CONFLICT,
                    "No se permite el cambio de estado solicitado.");
        }

        if (target == PublicationStatus.PUBLISHED
                && publication.getPublishedAt() == null) {
            if (publication.getPublishedAt() == null) {
                publication.setPublishedAt(Instant.now());
            }
        }

        publication.setStatus(target);

        return publicationMapper.toResponse(
                publicationRepository.saveAndFlush(publication));
    }

    @Transactional
    public void archive(String email, Long id, Long version) {

        changeStatus(
                email,
                id,
                new PublicationStatusRequest(
                        PublicationStatus.ARCHIVED,
                        version));
    }

    private void applyFields(
            Publication publication,
            String rawTitle,
            String rawDescription,
            BigDecimal price,
            Long categoryId,
            String municipalityCode) {

        String title = rawTitle.strip();
        String description = rawDescription.strip();

        if (title.codePointCount(0, title.length()) < 5 ||
                description.codePointCount(0, description.length()) < 10) {

            throw new PublicationException(
                    HttpStatus.BAD_REQUEST,
                    "El título o la descripción son demasiado cortos.");
        }

        var category = categoryRepository
                .findByIdAndActiveTrue(categoryId)
                .orElseThrow(() -> new PublicationException(
                        HttpStatus.BAD_REQUEST,
                        "La categoría no existe o está inactiva."));

        var municipality = municipalityRepository
                .findByCodeAndActiveTrue(municipalityCode)
                .orElseThrow(() -> new PublicationException(
                        HttpStatus.BAD_REQUEST,
                        "El municipio no existe o está inactivo."));

        publication.setTitle(title);
        publication.setDescription(description);
        publication.setPrice(price);
        publication.setCategory(category);
        publication.setMunicipality(municipality);
    }

    private User currentUser(String email) {

        return userRepository
                .findByEmailAndActiveTrue(email)
                .orElseThrow(() -> new PublicationException(
                        HttpStatus.UNAUTHORIZED,
                        "El usuario no está disponible."));
    }

    private PublicationException notFound() {

        return new PublicationException(
                HttpStatus.NOT_FOUND,
                "La publicación no existe.");
    }

    private Publication ownedPublication(String email, Long id) {

        User owner = currentUser(email);

        return publicationRepository
                .findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(this::notFound);
    }

    private void validateVersion(Publication publication, Long version) {

        if (version == null || version < 0) {
            throw new PublicationException(
                    HttpStatus.BAD_REQUEST,
                    "Debes proporcionar la versión de la publicación.");
        }

        if (!Objects.equals(publication.getVersion(), version)) {
            throw new PublicationException(
                    HttpStatus.CONFLICT,
                    "La publicación fue modificada. Recarga e inténtalo nuevamente.");
        }
    }

    private boolean canTransition(
            PublicationStatus current,
            PublicationStatus target) {

        return switch (current) {

            case DRAFT ->
                target == PublicationStatus.PUBLISHED ||
                        target == PublicationStatus.ARCHIVED;

            case PUBLISHED ->
                target == PublicationStatus.PAUSED ||
                        target == PublicationStatus.CLOSED ||
                        target == PublicationStatus.ARCHIVED;

            case PAUSED ->
                target == PublicationStatus.PUBLISHED ||
                        target == PublicationStatus.CLOSED ||
                        target == PublicationStatus.ARCHIVED;

            case CLOSED ->
                target == PublicationStatus.ARCHIVED;

            case ARCHIVED -> false;
        };
    }

    private boolean adminCanTransition(
            PublicationStatus current,
            PublicationStatus target) {

        return switch (current) {
            case DRAFT, CLOSED -> target == PublicationStatus.ARCHIVED;
            case PUBLISHED -> target == PublicationStatus.PAUSED
                    || target == PublicationStatus.ARCHIVED;
            case PAUSED -> target == PublicationStatus.PUBLISHED
                    || target == PublicationStatus.ARCHIVED;
            case ARCHIVED -> false;
        };
    }

    private PageRequest pagination(int page, int size, String sortField) {

        return pagination(
                page,
                size,
                Sort.by(
                        Sort.Order.desc(sortField),
                        Sort.Order.desc("id")));
    }

    private PageRequest pagination(int page, int size, Sort sort) {

        if (page < 0 || page > 10000 || size < 1 || size > 50) {
            throw new PublicationException(
                    HttpStatus.BAD_REQUEST,
                    "Paginación inválida.");
        }

        return PageRequest.of(page, size, sort);
    }
}
