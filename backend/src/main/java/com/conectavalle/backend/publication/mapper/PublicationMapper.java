package com.conectavalle.backend.publication.mapper;

import com.conectavalle.backend.publication.dto.PublicationResponse;
import com.conectavalle.backend.publication.entity.Publication;

import org.springframework.stereotype.Component;

@Component
public class PublicationMapper {

    public PublicationResponse toResponse(Publication publication) {

        return toResponse(publication, true);
    }

    public PublicationResponse toResponse(
            Publication publication,
            boolean includeContact) {

        return new PublicationResponse(
                publication.getId(),
                publication.getTitle(),
                publication.getDescription(),
                publication.getPrice(),
                publication.getStatus(),
                publication.getCategory().getId(),
                publication.getCategory().getName(),
                publication.getMunicipality().getCode(),
                publication.getMunicipality().getName(),
                publication.getOwner().getId(),
                publication.getOwner().getFirstName(),
                includeContact ? publication.getOwner().getPhone() : null,
                includeContact ? publication.getOwner().getWhatsapp() : null,
                publication.getPublishedAt(),
                publication.getCreatedAt(),
                publication.getUpdatedAt(),
                publication.getVersion()
        );
    }
}
