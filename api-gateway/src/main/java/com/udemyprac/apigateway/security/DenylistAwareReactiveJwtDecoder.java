package com.udemyprac.apigateway.security;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import reactor.core.publisher.Mono;

public class DenylistAwareReactiveJwtDecoder implements ReactiveJwtDecoder {
    private static final String KEY_PREFIX = "jwt:denylist:";

    private final ReactiveJwtDecoder delegate;
    private final ReactiveStringRedisTemplate redis;

    public DenylistAwareReactiveJwtDecoder(ReactiveJwtDecoder delegate, ReactiveStringRedisTemplate redis) {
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
    public Mono<Jwt> decode(String token) {
        return delegate.decode(token)
                .flatMap(jwt -> {
                    String jti = jwt.getId();
                    if (jti == null) {
                        return Mono.just(jwt);
                    }
                    return redis.hasKey(KEY_PREFIX + jti)
                            .flatMap(denied -> denied
                                    ? Mono.error(new BadJwtException("Token has been revoked"))
                                    : Mono.just(jwt));
                });

    }
}
