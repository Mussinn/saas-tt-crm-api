package kz.teethtech.crm.shared.audit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "t_business_audit_events")
@Getter @Setter
public class BusinessAuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "occurred_at", nullable = false, updatable = false) private ZonedDateTime occurredAt;
    @Column(name = "actor_user_id") private UUID actorUserId;
    @Column(name = "actor_email") private String actorEmail;
    @Column(nullable = false, length = 120) private String action;
    @Column(name = "resource_type", nullable = false, length = 120) private String resourceType;
    @Column(name = "resource_id") private String resourceId;
    @Column(name = "http_method", length = 10) private String httpMethod;
    @Column(name = "request_path", length = 1000) private String requestPath;
    @Column(name = "request_id", length = 100) private String requestId;
    @Column(name = "ip_address", length = 64) private String ipAddress;
    @Column(nullable = false) private boolean success;
    @Column(name = "error_code", length = 120) private String errorCode;
    @Column(columnDefinition = "TEXT") private String metadata;

    @PrePersist void initialize() { if (occurredAt == null) occurredAt = ZonedDateTime.now(); }
}
