package com.conectavalle.backend.publication.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record UpdatePublicationRequest(

        @NotBlank
        @Size(min = 5, max = 150)
        String title,

        @NotBlank
        @Size(min = 10, max = 5000)
        String description,

        @DecimalMin("0.00")
        @Digits(integer = 13, fraction = 2)
        BigDecimal price,

        @NotNull
        @Positive
        Long categoryId,

        @NotBlank
        @Pattern(regexp = "^76[0-9]{3}$")
        String municipalityCode,

        @NotNull
        @PositiveOrZero
        Long version
) {}
