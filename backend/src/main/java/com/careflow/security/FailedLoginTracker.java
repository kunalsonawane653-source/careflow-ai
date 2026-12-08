package com.careflow.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
public class FailedLoginTracker {

    private static final String KEY_PREFIX = "failed_login:";
    private static final String LOCK_PREFIX = "account_lock:";

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Value("${security.account-lockout.max-attempts:5}")
    private int maxAttempts;

    @Value("${security.account-lockout.base-lockout-minutes:15}")
    private int baseLockoutMinutes;

    @Value("${security.account-lockout.enabled:true}")
    private boolean enabled;

    public boolean isLocked(String username) {
        if (!enabled) return false;
        String lockKey = LOCK_PREFIX + username;
        return Boolean.TRUE.equals(redisTemplate.hasKey(lockKey));
    }

    public long getRemainingLockoutSeconds(String username) {
        String lockKey = LOCK_PREFIX + username;
        Long ttl = redisTemplate.getExpire(lockKey, TimeUnit.SECONDS);
        return ttl != null ? ttl : 0;
    }

    public void recordFailure(String username, String ip) {
        if (!enabled) return;

        String key = KEY_PREFIX + username;
        String current = redisTemplate.opsForValue().get(key);
        int attempts = current != null ? Integer.parseInt(current) : 0;
        attempts++;

        // Set with expiry - reset after base lockout period
        redisTemplate.opsForValue().set(key, String.valueOf(attempts), Duration.ofMinutes(baseLockoutMinutes * 2));

        // Lock if max attempts reached
        if (attempts >= maxAttempts) {
            lockAccount(username, attempts);
        }
    }

    public void recordSuccess(String username) {
        if (!enabled) return;
        String key = KEY_PREFIX + username;
        redisTemplate.delete(key);
    }

    public int getFailedAttempts(String username) {
        if (!enabled) return 0;
        String key = KEY_PREFIX + username;
        String current = redisTemplate.opsForValue().get(key);
        return current != null ? Integer.parseInt(current) : 0;
    }

    private void lockAccount(String username, int attempts) {
        // Exponential backoff: base * 2^(attempts - maxAttempts)
        long lockoutMinutes = baseLockoutMinutes * (1L << Math.max(0, attempts - maxAttempts));
        String lockKey = LOCK_PREFIX + username;
        redisTemplate.opsForValue().set(lockKey, "LOCKED", Duration.ofMinutes(lockoutMinutes));
    }

    public void unlockAccount(String username) {
        String key = KEY_PREFIX + username;
        String lockKey = LOCK_PREFIX + username;
        redisTemplate.delete(key);
        redisTemplate.delete(lockKey);
    }
}