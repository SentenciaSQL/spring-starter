package com.example.boilerplate.authentication.repository;

import com.example.boilerplate.authentication.entity.ActionToken;
import com.example.boilerplate.authentication.entity.ActionTokenType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ActionTokenRepository extends JpaRepository<ActionToken, UUID> {

    @Query("select t.userId from ActionToken t where t.tokenHash = :hash and t.type = :type")
    Optional<UUID> findUserIdByTokenHash(String hash, ActionTokenType type);

    Optional<ActionToken> findByTokenHash(String hash);

    boolean existsByUserIdAndTypeAndCreatedAtAfter(UUID userId, ActionTokenType type, Instant after);

    @Modifying(flushAutomatically = true)
    @Query("update ActionToken t set t.usedAt = :now where t.userId = :userId and t.type = :type and t.usedAt is null")
    int invalidate(UUID userId, ActionTokenType type, Instant now);

    @Modifying(flushAutomatically = true)
    @Query("update ActionToken t set t.usedAt = :now where t.userId = :userId and t.usedAt is null")
    int invalidateAll(UUID userId, Instant now);

    @Modifying
    @Query("delete from ActionToken t where t.expiresAt < :cutoff")
    int deleteExpired(Instant cutoff);
}
