package com.badsector.job.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    @Value("${app.security.login.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.security.login.block-duration-minutes:15}")
    private int blockDurationMinutes;

    private final StringRedisTemplate redisTemplate;

    private static final String PREFIX = "login_attempts:";

    public void loginFailed(String email) {
        String key = PREFIX + email;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, Duration.ofMinutes(blockDurationMinutes));
        }
    }

    public void loginSucceeded(String email) {
        redisTemplate.delete(PREFIX + email);
    }

    public boolean isBlocked(String email) {
        String value = redisTemplate.opsForValue().get(PREFIX + email);
        if (value == null) return false;
        return Integer.parseInt(value) >= maxAttempts;
    }

    public int getRemainingAttempts(String email) {
        String value = redisTemplate.opsForValue().get(PREFIX + email);
        if (value == null) return maxAttempts;
        return Math.max(0, maxAttempts - Integer.parseInt(value));
    }
}
