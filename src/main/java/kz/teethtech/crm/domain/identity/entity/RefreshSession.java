package kz.teethtech.crm.domain.identity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "t_refresh_sessions")
@Getter @Setter
public class RefreshSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;
    @Column(name = "expires_at", nullable = false)
    private ZonedDateTime expiresAt;
    @Column(name = "revoked_at")
    private ZonedDateTime revokedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replaced_by_id")
    private RefreshSession replacedBy;
    @Column(name = "user_agent", length = 500)
    private String userAgent;
    @Column(name = "ip_address", length = 64)
    private String ipAddress;
    @Column(name = "created_at", nullable = false, updatable = false)
    private ZonedDateTime createdAt;
    @Column(name = "last_used_at")
    private ZonedDateTime lastUsedAt;

    @PrePersist
    void initializeCreatedAt() {
        if (createdAt == null) createdAt = ZonedDateTime.now();
    }

    public boolean isUsableAt(ZonedDateTime now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }
}
