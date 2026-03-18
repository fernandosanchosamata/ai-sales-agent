package com.saas.aiagent.shared.redis.infrastructure;

import com.saas.aiagent.shared.redis.IdempotencyService;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisIdempotencyService implements IdempotencyService {

    private static final Duration TTL = Duration.ofHours(24);
    private final StringRedisTemplate redisTemplate;

    public RedisIdempotencyService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean markAsProcessed(String tenantId, String waMessageId) {
        String key = "wa:in:" + tenantId + ":" + waMessageId;
        Boolean created = redisTemplate.opsForValue().setIfAbsent(key, "1", TTL);
        return Boolean.TRUE.equals(created);
    }
}
