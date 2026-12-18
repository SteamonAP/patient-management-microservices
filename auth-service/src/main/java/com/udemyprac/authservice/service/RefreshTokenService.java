package com.udemyprac.authservice.service;

import com.udemyprac.authservice.exception.InvalidRefreshTokenException;
import com.udemyprac.authservice.model.RefreshToken;
import com.udemyprac.authservice.model.User;
import com.udemyprac.authservice.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration refreshTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               @Value("${jwt.refresh-ttl:7d}") Duration refreshTtl
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTtl = refreshTtl;
    }

    public record RotatedToken(User user,String refreshToken) {
    }

    @Transactional
    public String issue(User user) {
        String rawToken = generateRawToken();
        Instant now = Instant.now();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(rawToken));
        token.setFamilyId(UUID.randomUUID());
        token.setIssuedAt(now);
        token.setExpiresAt(now.plus(refreshTtl));
        token.setRevoked(false);
        refreshTokenRepository.save(token);
        return rawToken;
    }

    @Transactional
    public RotatedToken rotate(String rawToken) {
        RefreshToken current = refreshTokenRepository.findByTokenHashFetchUser(hash(rawToken))
                .orElseThrow(() -> new InvalidRefreshTokenException("Invalid refresh token"));

        if(current.isRevoked() || current.getExpiresAt().isBefore(Instant.now())) {
            revokeFamily(current.getFamilyId());
            throw new InvalidRefreshTokenException("Refresh token is no longer valid");
        }

        String newRawToken = generateRawToken();
        Instant now = Instant.now();

        RefreshToken next = new RefreshToken();
        next.setUser(current.getUser());
        next.setTokenHash(hash(newRawToken));
        next.setFamilyId(current.getFamilyId());
        next.setIssuedAt(now);
        next.setExpiresAt(now.plus(refreshTtl));
        next.setRevoked(false);
        refreshTokenRepository.save(next);

        current.setRevoked(true);
        current.setReplacedBy(next.getId());
        refreshTokenRepository.save(current);

        return new RotatedToken(current.getUser(),newRawToken);

    }

    @Transactional
    public void revoke(String rawToken){
        refreshTokenRepository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> revokeFamily(token.getFamilyId()));
    }

    private void revokeFamily(UUID familyId){
        List<RefreshToken> active = refreshTokenRepository.findByFamilyIdAndRevokedFalse(familyId);
        active.forEach(token -> token.setRevoked(true));
        refreshTokenRepository.saveAll(active);
    }

    private String generateRawToken(){
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        }catch (NoSuchAlgorithmException e){
            throw new IllegalStateException("SHA-256 algorithm not available",e);
        }
    }

}
