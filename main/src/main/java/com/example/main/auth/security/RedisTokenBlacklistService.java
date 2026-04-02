package com.example.main.auth.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class RedisTokenBlacklistService {

    private static final String PREFIX = "auth:blacklist:";

    private final StringRedisTemplate redisTemplate;

    public void blacklist(String tokenId, Instant expiresAt) {
        long ttlSeconds = Duration.between(Instant.now(), expiresAt).getSeconds();
        if (ttlSeconds <= 0) {
            return;
        }
        redisTemplate.opsForValue().set(PREFIX + tokenId, "1", Duration.ofSeconds(ttlSeconds));
    }

    public boolean isBlacklisted(String tokenId) {
        Boolean exists = redisTemplate.hasKey(PREFIX + tokenId);
        return Boolean.TRUE.equals(exists);
    }
}