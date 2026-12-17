package com.conectavalle.backend.publication.dto;

import com.conectavalle.backend.publication.entity.PublicationStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PublicationResponse(
        Long id,
        String title,
        String description,
        BigDecimal price,
        PublicationStatus status,
        Long categoryId,
        String categoryName,
        String municipalityCode,
        String municipalityName,
        Long ownerId,
        String ownerName,
        String ownerPhone,
        String ownerWhatsapp,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt,
        Long version
) {}
