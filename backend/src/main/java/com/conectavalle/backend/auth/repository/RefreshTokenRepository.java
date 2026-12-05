package com.conectavalle.backend.auth.repository;

import com.conectavalle.backend.auth.entity.RefreshToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(
            String tokenHash);

    @Query("""
            SELECT t.session.id
            FROM RefreshToken t
            WHERE t.tokenHash = :tokenHash
            """)
    Optional<UUID> findSessionIdByTokenHash(
            @Param("tokenHash") String tokenHash);
}