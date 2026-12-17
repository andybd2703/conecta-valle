package com.conectavalle.backend.publication.repository;

import com.conectavalle.backend.publication.entity.Publication;
import com.conectavalle.backend.publication.entity.PublicationStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface PublicationRepository
        extends JpaRepository<Publication, Long>,
        JpaSpecificationExecutor<Publication> {

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    @Override
    Page<Publication> findAll(Specification<Publication> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Page<Publication> findAllByStatus(
            PublicationStatus status,
            Pageable pageable);

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Optional<Publication> findByIdAndStatus(
            Long id,
            PublicationStatus status);

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Page<Publication> findAllByOwnerId(
            Long ownerId,
            Pageable pageable);

    @EntityGraph(attributePaths = {
            "owner", "category", "municipality"
    })
    Optional<Publication> findByIdAndOwnerId(
            Long id,
            Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Publication p
            WHERE p.id = :id
            AND p.owner.id = :ownerId
            """)
    Optional<Publication> findOwnedForUpdate(
            @Param("id") Long id,
            @Param("ownerId") Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Publication p
            WHERE p.id = :id
            """)
    Optional<Publication> findByIdForUpdate(@Param("id") Long id);
}
