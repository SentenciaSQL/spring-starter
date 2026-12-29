package com.example.boilerplate.authentication.service;

import com.example.boilerplate.authentication.repository.ActionTokenRepository;
import com.example.boilerplate.authentication.repository.UserSessionRepository;
import com.example.boilerplate.config.properties.AuthProperties;
import com.example.boilerplate.user.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenCleanupJob {

    private final UserSessionRepository sessions;
    private final ActionTokenRepository actionTokens;
    private final UserRepository users;
    private final AuthProperties properties;
    private final Clock clock;

    @Scheduled(cron = "${app.auth.cleanup-cron}")
    @Transactional
    public void purgeStaleTokens() {
        Instant cutoff = clock.instant().minus(properties.expiredTokenRetention());
        int purgedSessions = sessions.deleteStale(cutoff);
        int purgedTokens = actionTokens.deleteExpired(cutoff);
        log.info("Purged {} stale sessions and {} expired action tokens", purgedSessions, purgedTokens);
    }

    @Scheduled(fixedDelayString = "PT1M")
    @Transactional
    public void releaseExpiredLocks() {
        users.releaseExpiredLocks(clock.instant());
    }
}
