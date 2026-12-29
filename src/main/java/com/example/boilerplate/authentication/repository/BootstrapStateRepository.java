package com.example.boilerplate.authentication.repository;

import java.sql.Timestamp;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BootstrapStateRepository {

    private final JdbcClient jdbc;

    public record State(String setupTokenHash, boolean completed) {
    }

    public State lock() {
        return jdbc.sql("SELECT setup_token_hash, completed_at FROM bootstrap_state WHERE id = 1 FOR UPDATE")
                .query((rs, row) -> new State(rs.getString(1), rs.getTimestamp(2) != null))
                .single();
    }

    public void storeSetupToken(String hash) {
        jdbc.sql("UPDATE bootstrap_state SET setup_token_hash = ? WHERE id = 1").param(1, hash).update();
    }

    public void complete(Instant now) {
        jdbc.sql("UPDATE bootstrap_state SET setup_token_hash = NULL, completed_at = COALESCE(completed_at, ?) WHERE id = 1")
                .param(1, Timestamp.from(now)).update();
    }
}
