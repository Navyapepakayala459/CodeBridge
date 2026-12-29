package com.codebridge.security;

import com.codebridge.common.ApiException;
import com.codebridge.configuration.CodeBridgeProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** Token buckets kept in memory. This is enough for one backend server. */
@Component
public class RateLimiter {
    private final CodeBridgeProperties.RateLimit limits;
    private final Cache<String, Bucket> buckets =
            Caffeine.newBuilder().expireAfterAccess(Duration.ofMinutes(10)).maximumSize(100_000).build();

    public RateLimiter(CodeBridgeProperties properties) {
        this.limits = properties.rateLimit();
    }

    public void checkLogin(String address, String email) {
        check("login-ip:" + address, limits.loginPerMinute() * 3);
        check("login-email:" + email, limits.loginPerMinute());
    }

    public void checkRegistration(String address) {
        check("register:" + address, limits.loginPerMinute());
    }

    public void checkAi(Long userId) {
        check("ai:" + userId, limits.aiPerMinute());
    }

    public void checkExecution(Long userId) {
        check("run:" + userId, limits.executionPerMinute());
    }

    private void check(String key, int perMinute) {
        var bucket = buckets.get(key, k -> Bucket.builder()
                .addLimit(l -> l.capacity(perMinute).refillGreedy(perMinute, Duration.ofMinutes(1))).build());
        if (!bucket.tryConsume(1)) {
            throw ApiException.tooMany("Too many requests. Please wait a minute and try again.");
        }
    }
}
