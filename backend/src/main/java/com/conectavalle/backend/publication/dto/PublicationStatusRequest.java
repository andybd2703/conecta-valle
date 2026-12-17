package com.conectavalle.backend.publication.dto;

import com.conectavalle.backend.publication.entity.PublicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record PublicationStatusRequest(
        @NotNull PublicationStatus status,
        @NotNull @PositiveOrZero Long version
) {}
