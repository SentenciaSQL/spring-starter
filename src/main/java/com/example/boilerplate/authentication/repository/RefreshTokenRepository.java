package com.example.boilerplate.authentication.repository;

import com.example.boilerplate.authentication.entity.RefreshToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    @Query("select t.sessionId from RefreshToken t where t.tokenHash = :hash")
    Optional<UUID> findSessionIdByTokenHash(String hash);

    Optional<RefreshToken> findByTokenHash(String hash);
}
