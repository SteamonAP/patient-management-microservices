package com.udemyprac.authservice.util;


import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

@Component
public class JwtUtil {
    private final Key secretKey;
    private final Duration accessTtl;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.access-ttl:15m}") Duration accessTtl
                   ) {
        byte[] keyBytes = Base64.getDecoder().decode(secret.getBytes(StandardCharsets.UTF_8));
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessTtl = accessTtl;
    }

    public String generateToken(String userId, String email, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId)
                .claim("email",email)
                .claim("role",role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTtl)))
                .signWith(secretKey)
                .compact();
    }

    public long getAccessTtlSeconds() {
        return accessTtl.toSeconds();
    }

    public void validateToken(String token) {
        try {

            Jwts.parser().verifyWith((SecretKey) secretKey)
                    .build()
                    .parseSignedClaims(token);

        }catch (SignatureException e){
            throw new JwtException("Invalid JWT Signature");
        }catch (JwtException e){
            throw new JwtException("Invalid JWT");
        }

    }
}
