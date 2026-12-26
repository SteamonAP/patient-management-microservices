package com.pm.patientservice.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

public class DenylistAwareJwtDecoder implements JwtDecoder {
    private static final String KEY_PREFIX = "jwt:denylist:";

    private final JwtDecoder delegate;
    private final StringRedisTemplate redis;

    public DenylistAwareJwtDecoder(JwtDecoder delegate, StringRedisTemplate redis) {
        this.delegate = delegate;
        this.redis = redis;
    }

    /**
     * Decodes the JWT from its compact claims representation format and returns a
     * {@link Jwt}.
     *
     * @param token the JWT value
     * @return a {@link Jwt}
     * @throws JwtException if an error occurs while attempting to decode the JWT
     */
    @Override
    public Jwt decode(String token) throws JwtException {
        Jwt jwt = delegate.decode(token);
        String jti = jwt.getId();
        if (jti != null && Boolean.TRUE.equals(redis.hasKey(KEY_PREFIX + jti))) {
            throw new BadJwtException("Token has been revoked");
        }
        return jwt;
    }
}
