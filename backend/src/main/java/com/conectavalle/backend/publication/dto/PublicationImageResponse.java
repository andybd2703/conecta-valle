package com.conectavalle.backend.publication.dto;

import java.time.Instant;

public record PublicationImageResponse(
        Long id,
        Long publicationId,
        String contentType,
        Long sizeBytes,
        Short sortOrder,
        String url,
        Instant createdAt
) {}
