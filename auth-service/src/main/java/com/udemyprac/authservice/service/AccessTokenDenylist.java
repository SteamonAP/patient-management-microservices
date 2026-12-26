package com.udemyprac.authservice.service;

import com.udemyprac.authservice.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccessTokenDenylist {
    private static final String KEY_PREFIX = "jwt:denylist:";

    private final StringRedisTemplate redis;
    private final JwtUtil jwtUtil;

    public void revoke(String rawAccessToken) {
        if (rawAccessToken == null || rawAccessToken.isBlank()){
            return;
        }

        try {
            Claims claims = jwtUtil.parse(rawAccessToken);
            Duration ttl = Duration.between(Instant.now(), claims.getExpiration().toInstant());
            if(ttl.isNegative() || ttl.isZero()) {
                return;
            }
            redis.opsForValue().set(KEY_PREFIX + claims.getId(),"revoked",ttl);
        } catch (JwtException e){
            log.debug("Skipping denylist for unparseable access token: {}", e.getMessage());
        }
    }

    public boolean isRevoked(String rawAccessToken) {
        if(rawAccessToken == null || rawAccessToken.isBlank()){
            return false;
        }
        try {
            Claims claims = jwtUtil.parse(rawAccessToken);
            return Boolean.TRUE.equals(redis.hasKey(KEY_PREFIX + claims.getId()));
        } catch (JwtException e) {
            return false;
        }
    }
}
