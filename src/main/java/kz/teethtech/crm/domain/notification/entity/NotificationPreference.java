package kz.teethtech.crm.domain.notification.entity;
import jakarta.persistence.*;import kz.teethtech.crm.domain.identity.entity.User;import lombok.Getter;import lombok.Setter;import org.springframework.data.domain.Persistable;import java.time.ZonedDateTime;import java.util.UUID;
@Entity @Table(name="t_notification_preferences") @Getter @Setter
public class NotificationPreference implements Persistable<UUID> {
 @Id @Column(name="user_id") private UUID userId;
 @Transient private boolean newEntity=true;
 @OneToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id",insertable=false,updatable=false) private User user;
 @Column(name="in_app_enabled") private boolean inAppEnabled=true; @Column(name="email_enabled") private boolean emailEnabled;
 @Column(name="telegram_enabled") private boolean telegramEnabled; @Column(name="telegram_chat_id") private String telegramChatId;
 @Column(name="task_assigned") private boolean taskAssigned=true; @Column(name="deadline_warning") private boolean deadlineWarning=true;
 @Column(name="task_overdue") private boolean taskOverdue=true; @Column(name="quality_incident") private boolean qualityIncident=true;
 @Column(name="stock_warning") private boolean stockWarning=true; @Column(name="updated_at") private ZonedDateTime updatedAt;
 @Override public UUID getId(){return userId;}
 @Override public boolean isNew(){return newEntity;}
 @PostLoad @PostPersist void markPersisted(){newEntity=false;}
 @PrePersist @PreUpdate void touch(){updatedAt=ZonedDateTime.now();}
}
