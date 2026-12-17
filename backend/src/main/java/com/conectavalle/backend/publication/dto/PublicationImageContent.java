package com.conectavalle.backend.publication.dto;

public record PublicationImageContent(
        byte[] bytes,
        String contentType
) {}
