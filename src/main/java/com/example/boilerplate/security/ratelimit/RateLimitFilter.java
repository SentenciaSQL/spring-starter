package com.example.boilerplate.security.ratelimit;

import com.example.boilerplate.security.handler.SecurityErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** Limits requests per client address and endpoint. Instantiated by the security configuration only. */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;
    private final SecurityErrorWriter writer;
    private final List<Rule> rules;

    public RateLimitFilter(RateLimiter rateLimiter, SecurityErrorWriter writer, List<String> paths) {
        this.rateLimiter = rateLimiter;
        this.writer = writer;
        this.rules = paths.stream()
                .map(path -> new Rule(path, PathPatternRequestMatcher.pathPattern(path)))
                .toList();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        for (Rule rule : rules) {
            if (rule.matcher().matches(request)) {
                Duration retryAfter = rateLimiter.tryAcquire(request.getRemoteAddr() + "|" + rule.path());
                if (!retryAfter.isZero()) {
                    long seconds = Math.max(1, (retryAfter.toMillis() + 999) / 1000);
                    response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
                    writer.write(response, HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                            "Too many requests. Please try again later");
                    return;
                }
                break;
            }
        }
        chain.doFilter(request, response);
    }

    private record Rule(String path, RequestMatcher matcher) {
    }
}
