package com.conectavalle.backend.auth.repository;

import com.conectavalle.backend.auth.entity.AuthSession;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionRepository
        extends JpaRepository<AuthSession, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s FROM AuthSession s
            WHERE s.id = :id
            """)
    Optional<AuthSession> findByIdForUpdate(
            @Param("id") UUID id);

    @Query("""
            SELECT s.id FROM AuthSession s
            WHERE s.user.email = :email
            AND s.revokedAt IS NULL
            ORDER BY s.id
            """)
    List<UUID> findUnrevokedSessionIdsByEmail(
            @Param("email") String email);
}