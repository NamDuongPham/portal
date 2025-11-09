package com.portal.portal.redis;

import java.time.Duration;
import java.util.Date;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class TokenBlacklistService {

    private final StringRedisTemplate redisTemplate;

    public TokenBlacklistService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void revoke(String jti, Date expiresAt) {
        long ttlSeconds = Math.max(1, (expiresAt.getTime() - System.currentTimeMillis()) / 1000);
        redisTemplate.opsForValue().set(key(jti), "revoked", Duration.ofSeconds(ttlSeconds));
    }

    public boolean isRevoked(String jti) {
        Boolean hasKey = redisTemplate.hasKey(key(jti));
        return hasKey != null && hasKey;
    }

    private String key(String jti) {
        return "blacklist:" + jti;
    }
}



