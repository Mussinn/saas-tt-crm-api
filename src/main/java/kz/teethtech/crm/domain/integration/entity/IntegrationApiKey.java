package kz.teethtech.crm.domain.integration.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.ZonedDateTime;
import java.util.UUID;

@Entity @Table(name = "t_integration_api_keys") @Getter @Setter
public class IntegrationApiKey {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_code", nullable = false) private IntegrationSource source;
    @Column(nullable = false, length = 100) private String name;
    @Column(name = "key_prefix", nullable = false, length = 16) private String keyPrefix;
    @Column(name = "key_hash", nullable = false, unique = true, length = 64) private String keyHash;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "expires_at") private ZonedDateTime expiresAt;
    @Column(name = "last_used_at") private ZonedDateTime lastUsedAt;
    @Column(name = "created_by") private UUID createdBy;
    @Column(name = "created_at", nullable = false, updatable = false) private ZonedDateTime createdAt;
    @Column(name = "revoked_at") private ZonedDateTime revokedAt;
    @PrePersist void initialize() { if (createdAt == null) createdAt = ZonedDateTime.now(); }
}
