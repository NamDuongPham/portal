package com.portal.portal.redis;

import java.time.Duration;
import java.util.Date;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RefreshTokenService {

    private final StringRedisTemplate redisTemplate;

    public RefreshTokenService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void saveRefreshToken(String token, String username, Date expiresAt) {
        long ttlSeconds = Math.max(1, (expiresAt.getTime() - System.currentTimeMillis()) / 1000);
        redisTemplate.opsForValue().set(key(token), username, Duration.ofSeconds(ttlSeconds));
    }

    public boolean exists(String token) {
        Boolean hasKey = redisTemplate.hasKey(key(token));
        return hasKey != null && hasKey;
    }

    public void deleteRefreshToken(String token) {
        redisTemplate.delete(key(token));
    }

    private String key(String token) {
        return "refresh_token:" + token;
    }
}

