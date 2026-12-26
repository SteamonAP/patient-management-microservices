package com.udemyprac.authservice.util;


import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {
    private final PrivateKey signingKey;
    private final PublicKey verificationKey;
    private final String keyId;
    private final String issuer;
    //    private final Key secretKey;
    private final Duration accessTtl;

    public JwtUtil(RSAKey jwtRsaKey,
                   @Value("${jwt.issuer}") String issuer,
                   @Value("${jwt.access-ttl:15m}") Duration accessTtl
    ) throws JOSEException {
        this.signingKey = jwtRsaKey.toPrivateKey();
        this.verificationKey = jwtRsaKey.toPublicKey();
        this.keyId = jwtRsaKey.getKeyID();
        this.issuer = issuer;
//        byte[] keyBytes = Base64.getDecoder().decode(secret.getBytes(StandardCharsets.UTF_8));
//        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessTtl = accessTtl;
    }

    public String generateToken(String userId, String email, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(userId)
                .issuer(issuer)
                .claim("email", email)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTtl)))
                .header().keyId(keyId).and()
                .signWith(signingKey)
                .compact();
    }

    public long getAccessTtlSeconds() {
        return accessTtl.toSeconds();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(verificationKey).build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public void validateToken(String token) {
        try {

            Jwts.parser().verifyWith(verificationKey)
                    .build()
                    .parseSignedClaims(token);

        } catch (SignatureException e) {
            throw new JwtException("Invalid JWT Signature");
        } catch (JwtException e) {
            throw new JwtException("Invalid JWT");
        }

    }
}
