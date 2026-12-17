package com.conectavalle.backend.publication.service;

import com.conectavalle.backend.publication.dto.*;
import com.conectavalle.backend.publication.entity.*;
import com.conectavalle.backend.publication.exception.PublicationException;
import com.conectavalle.backend.publication.repository.*;
import com.conectavalle.backend.storage.service.ObjectStorageService;
import com.conectavalle.backend.storage.exception.StorageException;
import com.conectavalle.backend.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicationImageService {

    private static final int MAX_IMAGES = 5;
    private static final String BASE = "/api/v1/publications";

    private final PublicationRepository publicationRepository;
    private final PublicationImageRepository imageRepository;
    private final UserRepository userRepository;
    private final ObjectStorageService storageService;
    private final PublicationImageValidator validator;

    public List<PublicationImageResponse> findPublic(Long publicationId) {

        publicPublication(publicationId);

        return imageRepository
                .findAllByPublicationIdOrderBySortOrderAsc(publicationId)
                .stream()
                .map(image -> toResponse(image, false))
                .toList();
    }

    public List<PublicationImageResponse> findMine(
            String email, Long publicationId) {

        ownedPublication(email, publicationId);

        return imageRepository
                .findAllByPublicationIdOrderBySortOrderAsc(publicationId)
                .stream()
                .map(image -> toResponse(image, true))
                .toList();
    }

    public PublicationImageContent downloadPublic(
            Long publicationId, Long imageId) {

        publicPublication(publicationId);

        return download(publicationId, imageId);
    }

    public PublicationImageContent downloadMine(
            String email, Long publicationId, Long imageId) {

        ownedPublication(email, publicationId);

        return download(publicationId, imageId);
    }

    @Transactional
    public PublicationImageResponse upload(
            String email,
            Long publicationId,
            MultipartFile file) {

        Publication publication = ownedForUpdate(
                email, publicationId);

        validateEditable(publication);

        var images = imageRepository
                .findAllByPublicationIdOrderBySortOrderAsc(publicationId);

        if (images.size() >= MAX_IMAGES) {

            throw new PublicationException(
                    HttpStatus.CONFLICT,
                    "La publicación ya tiene cinco imágenes.");
        }

        short position = nextPosition(images);

        var content = validator.validate(file);

        String extension = content.contentType().equals("image/jpeg")
                ? ".jpg"
                : ".png";

        String objectKey = "publications/"
                + publicationId + "/"
                + UUID.randomUUID()
                + extension;

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_ROLLED_BACK) {
                            deleteSafely(objectKey);
                        }

                        if (status == STATUS_UNKNOWN) {
                            log.warn(
                                    "Unknown transaction status for object {}",
                                    objectKey);
                        }
                    }
                });

        storageService.upload(
                objectKey,
                content.bytes(),
                content.contentType());

        PublicationImage image = new PublicationImage();

        image.setPublication(publication);
        image.setObjectKey(objectKey);
        image.setContentType(content.contentType());
        image.setSizeBytes((long) content.bytes().length);
        image.setSortOrder(position);

        return toResponse(
                imageRepository.saveAndFlush(image),
                true);
    }

    @Transactional
    public void delete(
            String email,
            Long publicationId,
            Long imageId) {

        Publication publication = ownedForUpdate(
                email, publicationId);

        validateEditable(publication);

        PublicationImage image = findImage(
                publicationId, imageId);

        String objectKey = image.getObjectKey();

        imageRepository.delete(image);
        imageRepository.flush();

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        deleteSafely(objectKey);
                    }
                });
    }

    private PublicationImageContent download(
            Long publicationId, Long imageId) {

        PublicationImage image = findImage(
                publicationId, imageId);

        byte[] bytes = storageService.download(
                image.getObjectKey());

        if (bytes.length != image.getSizeBytes()) {
            throw new StorageException(
                    "El tamaño del objeto almacenado no coincide.",
                    null);
        }

        return new PublicationImageContent(
                bytes,
                image.getContentType());
    }

    private Publication publicPublication(Long publicationId) {

        return publicationRepository
                .findByIdAndStatus(
                        publicationId,
                        PublicationStatus.PUBLISHED)
                .orElseThrow(() -> notFound());
    }

    private Publication ownedPublication(
            String email, Long publicationId) {

        return publicationRepository
                .findByIdAndOwnerId(
                        publicationId,
                        currentOwnerId(email))
                .orElseThrow(() -> notFound());
    }

    private Publication ownedForUpdate(
            String email, Long publicationId) {

        return publicationRepository
                .findOwnedForUpdate(
                        publicationId,
                        currentOwnerId(email))
                .orElseThrow(() -> notFound());
    }

    private Long currentOwnerId(String email) {

        return userRepository
                .findByEmailAndActiveTrue(email)
                .orElseThrow(() -> new PublicationException(
                        HttpStatus.UNAUTHORIZED,
                        "El usuario no está disponible."))
                .getId();
    }

    private PublicationImage findImage(
            Long publicationId, Long imageId) {

        return imageRepository
                .findByIdAndPublicationId(
                        imageId, publicationId)
                .orElseThrow(() -> new PublicationException(
                        HttpStatus.NOT_FOUND,
                        "Imagen no encontrada."));
    }

    private void validateEditable(Publication publication) {

        if (publication.getStatus() == PublicationStatus.CLOSED
                || publication.getStatus() == PublicationStatus.ARCHIVED) {

            throw new PublicationException(
                    HttpStatus.CONFLICT,
                    "No puedes modificar imágenes de una publicación cerrada o archivada.");
        }
    }

    private short nextPosition(List<PublicationImage> images) {

        boolean[] occupied = new boolean[MAX_IMAGES];

        for (PublicationImage image : images) {
            occupied[image.getSortOrder()] = true;
        }

        for (short position = 0; position < MAX_IMAGES; position++) {

            if (!occupied[position]) {
                return position;
            }
        }

        throw new PublicationException(
                HttpStatus.CONFLICT,
                "No hay posiciones disponibles.");
    }

    private PublicationImageResponse toResponse(
            PublicationImage image, boolean privateAccess) {

        Long publicationId = image.getPublication().getId();

        String url = BASE
                + (privateAccess ? "/mine/" : "/")
                + publicationId
                + "/images/"
                + image.getId();

        return new PublicationImageResponse(
                image.getId(),
                publicationId,
                image.getContentType(),
                image.getSizeBytes(),
                image.getSortOrder(),
                url,
                image.getCreatedAt());
    }

    private void deleteSafely(String objectKey) {

        try {

            storageService.delete(objectKey);

        } catch (StorageException ex) {

            log.error(
                    "Storage cleanup failed for object {}",
                    objectKey, ex);
        }
    }

    private PublicationException notFound() {

        return new PublicationException(
                HttpStatus.NOT_FOUND,
                "Publicación no encontrada.");
    }
}
