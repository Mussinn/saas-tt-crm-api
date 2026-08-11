package kz.teethtech.crm.domain.integration.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "t_telegram_bot_settings")
@Getter @Setter
public class TelegramBotSettings {
    @Id private Short id = 1;
    @Column(nullable = false) private boolean enabled;
    @Column(name = "bot_token_encrypted", columnDefinition = "TEXT") private String botTokenEncrypted;
    @Column(name = "webhook_secret_encrypted", columnDefinition = "TEXT") private String webhookSecretEncrypted;
    @Column(name = "webhook_url", length = 500) private String webhookUrl;
    @Column(name = "bot_username", length = 100) private String botUsername;
    @Column(name = "commands_json", nullable = false, columnDefinition = "TEXT") private String commandsJson;
    @Column(name = "updated_at", nullable = false) private ZonedDateTime updatedAt;
    @Column(name = "updated_by") private UUID updatedBy;

    @PrePersist @PreUpdate
    void touch() { updatedAt = ZonedDateTime.now(); }
}

