package com.conectavalle.backend.publication.repository;

import com.conectavalle.backend.publication.entity.PublicationImage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PublicationImageRepository
        extends JpaRepository<PublicationImage, Long> {

    List<PublicationImage>
        findAllByPublicationIdOrderBySortOrderAsc(Long publicationId);

    Optional<PublicationImage>
        findByIdAndPublicationId(Long id, Long publicationId);
}
