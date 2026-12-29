package com.example.boilerplate.security.ratelimit;

import java.time.Duration;

/** Rate limiting strategy. Provide a distributed implementation (e.g. Redis) for multi-instance deployments. */
public interface RateLimiter {

    /** @return {@link Duration#ZERO} when the request is allowed, otherwise how long the client should wait */
    Duration tryAcquire(String key);
}
