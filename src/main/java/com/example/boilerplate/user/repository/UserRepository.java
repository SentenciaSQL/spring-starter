package com.example.boilerplate.user.repository;

import com.example.boilerplate.user.entity.User;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findByEmailForUpdate(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(UUID id);

    @Query("select count(u) > 0 from User u join u.roles r where r.code = :roleCode")
    boolean existsByRoleCode(String roleCode);

    @Query("""
            select count(u) from User u join u.roles r
            where r.code = :roleCode and u.id <> :excludedId and u.enabled = true
              and u.password is not null
              and (u.accountNonLocked = true or u.lockedUntil <= :now)
            """)
    long countOtherActiveWithRole(String roleCode, UUID excludedId, Instant now);

    @Modifying
    @Query("""
            update User u set u.accountNonLocked = true, u.lockedUntil = null,
                u.failedLoginAttempts = 0, u.version = u.version + 1
            where u.accountNonLocked = false and u.lockedUntil <= :now
            """)
    int releaseExpiredLocks(Instant now);
}
