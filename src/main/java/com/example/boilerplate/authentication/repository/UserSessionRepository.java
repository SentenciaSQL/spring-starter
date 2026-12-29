package com.example.boilerplate.authentication.repository;

import com.example.boilerplate.authentication.entity.UserSession;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    @Query("select s.userId from UserSession s where s.id = :id")
    Optional<UUID> findUserIdById(UUID id);

    @Query("""
            select s from UserSession s
            where s.userId = :userId and s.revokedAt is null and s.expiresAt > :now
            order by s.lastUsedAt desc
            """)
    List<UserSession> findActiveByUserId(UUID userId, Instant now);

    @Modifying(flushAutomatically = true)
    @Query("""
            update UserSession s set s.revokedAt = :now, s.revokedReason = :reason
            where s.userId = :userId and s.revokedAt is null
            """)
    int revokeAllByUserId(UUID userId, Instant now, String reason);

    @Modifying(flushAutomatically = true)
    @Query("""
            update UserSession s set s.revokedAt = :now, s.revokedReason = :reason
            where s.userId = :userId and s.id <> :keptId and s.revokedAt is null
            """)
    int revokeOthersByUserId(UUID userId, UUID keptId, Instant now, String reason);

    @Modifying
    @Query("delete from UserSession s where s.expiresAt < :cutoff or s.revokedAt < :cutoff")
    int deleteStale(Instant cutoff);
}
