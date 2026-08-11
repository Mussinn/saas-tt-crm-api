package kz.teethtech.crm.domain.notification.repository;
import kz.teethtech.crm.domain.notification.entity.NotificationPreference;import org.springframework.data.jpa.repository.JpaRepository;import java.util.Optional;import java.util.UUID;
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference,UUID>{Optional<NotificationPreference> findByTelegramChatId(String telegramChatId);}
