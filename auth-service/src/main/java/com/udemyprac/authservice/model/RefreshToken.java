package com.udemyprac.authservice.model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "refresh_tokens",
        indexes = @Index(name = "idx_refresh_tokens_user_id",columnList = "user_id"))
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "user_id",nullable = false)
    private User user;

    @Column(name = "token_hash",nullable = false,unique = true,length = 64)
    private String tokenHash;

    @Column(name = "family_id",nullable = false)
    private UUID familyId;

    @Column(name = "issued_at",nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at",nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked;

    @Column(name = "replaced_by")
    private UUID replacedBy;
}
