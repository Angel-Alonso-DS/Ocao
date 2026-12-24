package dev.alonso.ocao.ratelimit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class RateLimiterService {
    private static final Logger log = LoggerFactory.getLogger(RateLimiterService.class);
    private static final String WINDOW_TTL_SECONDS = "120";

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> redisScript;

    public RateLimiterService(StringRedisTemplate redis, DefaultRedisScript<Long> redisScript) {
        this.redis = redis;
        this.redisScript = redisScript;
    }

    public RateLimitResult checkLimit(UUID projectId, int limitRpm) {
        long now = Instant.now().getEpochSecond();
        long epochMinute = now / 60;
        String key = "ratelimit:" + projectId + ":" + epochMinute;

        Long current;
        try {
            current = redis.execute(redisScript, List.of(key), WINDOW_TTL_SECONDS);
        } catch (DataAccessException ex) {
            log.error("Redis unavailable while checking rate limit for project={}", projectId, ex);
            throw new RateLimiterUnavailableException("Redis unavailable", ex);
        }

        if (current == null) {
            log.error("Redis Lua script returned null for key={}", key);
            throw new RateLimiterUnavailableException("Redis returned an empty response");
        }

        boolean allowed = current <= limitRpm;
        long remaining = Math.max(0, limitRpm - current);
        long retryAfterSeconds = allowed ? 0 : (60 - (now % 60));

        return new RateLimitResult(allowed, limitRpm, remaining, retryAfterSeconds);
    }
}
