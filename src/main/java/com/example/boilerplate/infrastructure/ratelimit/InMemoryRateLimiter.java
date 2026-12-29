package com.example.boilerplate.infrastructure.ratelimit;

import com.example.boilerplate.config.properties.SecurityProperties;
import com.example.boilerplate.security.ratelimit.RateLimiter;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Per-instance token bucket limiter with bounded, least-recently-used eviction. */
@Component
public class InMemoryRateLimiter implements RateLimiter {

    private final int capacity;
    private final double nanosPerToken;
    private final Map<String, Bucket> buckets;

    public InMemoryRateLimiter(SecurityProperties properties) {
        SecurityProperties.RateLimit config = properties.rateLimit();
        if (config.refillPeriod().isZero() || config.refillPeriod().isNegative()) {
            throw new IllegalStateException("app.security.rate-limit.refill-period must be positive");
        }
        this.capacity = config.capacity();
        this.nanosPerToken = (double) config.refillPeriod().toNanos() / capacity;
        this.buckets = new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Bucket> eldest) {
                return size() > config.maxTrackedClients();
            }
        };
    }

    @Override
    public synchronized Duration tryAcquire(String key) {
        long now = System.nanoTime();
        Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(capacity, now));
        bucket.tokens = Math.min(capacity, bucket.tokens + (now - bucket.updatedAt) / nanosPerToken);
        bucket.updatedAt = now;
        if (bucket.tokens >= 1) {
            bucket.tokens -= 1;
            return Duration.ZERO;
        }
        return Duration.ofNanos((long) Math.ceil((1 - bucket.tokens) * nanosPerToken));
    }

    private static final class Bucket {
        private double tokens;
        private long updatedAt;

        private Bucket(double tokens, long updatedAt) {
            this.tokens = tokens;
            this.updatedAt = updatedAt;
        }
    }
}
