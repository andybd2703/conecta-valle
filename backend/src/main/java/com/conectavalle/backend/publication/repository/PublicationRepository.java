package com.conectavalle.backend.publication.repository;

import com.conectavalle.backend.publication.entity.Publication;
import com.conectavalle.backend.publication.entity.PublicationStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PublicationRepository
        extends JpaRepository<Publication, Long> {

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Page<Publication> findAllByStatus(
            PublicationStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Optional<Publication> findByIdAndStatus(
            Long id,
            PublicationStatus status
    );

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Page<Publication> findAllByOwnerId(
            Long ownerId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Optional<Publication> findByIdAndOwnerId(
            Long id,
            Long ownerId
    );
}
