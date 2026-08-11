package kz.teethtech.crm.domain.notification.service;

import kz.teethtech.crm.domain.identity.exception.UserNotFoundException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.notification.dto.*;
import kz.teethtech.crm.domain.notification.entity.*;
import kz.teethtech.crm.domain.notification.exception.NotificationNotFoundException;
import kz.teethtech.crm.domain.notification.exception.NotificationBusinessException;
import kz.teethtech.crm.domain.notification.repository.*;
import kz.teethtech.crm.shared.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.ZonedDateTime;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notifications;
    private final NotificationPreferenceRepository preferences;
    private final UserRepository users;
    private final ObjectProvider<OutboxService> outboxProvider;

    @Transactional
    public void send(UUID userId, String type, String title, String message, String resourceType, UUID resourceId) {
        var user = users.findByIdAndDeletedAtIsNull(userId).orElseThrow(() -> new UserNotFoundException(userId));
        var preference = preferences.findById(userId).orElse(null);
        if (preference != null && !eventEnabled(preference, type)) return;
        if (preference == null || preference.isInAppEnabled()) {
            Notification notification = new Notification();
            notification.setUser(user); notification.setType(type); notification.setTitle(title);
            notification.setMessage(message); notification.setResourceType(resourceType); notification.setResourceId(resourceId);
            notifications.save(notification);
        }
        if (preference != null && preference.isEmailEnabled()) {
            outboxProvider.getObject().enqueue("NOTIFICATION_EMAIL", resourceType, resourceId,
                    new NotificationDeliveryPayload(user.getEmail(), null, title, message));
        }
        if (preference != null && preference.isTelegramEnabled() && preference.getTelegramChatId() != null) {
            outboxProvider.getObject().enqueue("NOTIFICATION_TELEGRAM", resourceType, resourceId,
                    new NotificationDeliveryPayload(null, preference.getTelegramChatId(), title, message));
        }
    }

    private boolean eventEnabled(NotificationPreference p, String type) {
        return switch (type) {
            case "TASK_ASSIGNED" -> p.isTaskAssigned();
            case "SLA_WARNING" -> p.isDeadlineWarning();
            case "SLA_BREACHED", "SLA_ESCALATION" -> p.isTaskOverdue();
            case "QUALITY_INCIDENT" -> p.isQualityIncident();
            case "STOCK_WARNING" -> p.isStockWarning();
            default -> true;
        };
    }

    @Transactional(readOnly=true) public Page<NotificationDto> getMine(UUID userId,Pageable p){return notifications.findByUser_IdOrderByCreatedAtDesc(userId,p).map(this::dto);}
    @Transactional(readOnly=true) public long unread(UUID userId){return notifications.countByUser_IdAndReadAtIsNull(userId);}
    @Transactional public void read(UUID id,UUID userId){Notification n=notifications.findById(id).filter(x->x.getUser().getId().equals(userId)).orElseThrow(()->new NotificationNotFoundException(id));if(n.getReadAt()==null)n.setReadAt(ZonedDateTime.now());}
    @Transactional(readOnly=true) public NotificationPreferenceDto getPreference(UUID userId){return preferences.findById(userId).map(this::dto).orElse(new NotificationPreferenceDto(true,false,false,null,true,true,true,true,true));}
    @Transactional public NotificationPreferenceDto savePreference(UUID userId,NotificationPreferenceDto d){var user=users.findByIdAndDeletedAtIsNull(userId).orElseThrow(()->new UserNotFoundException(userId));var p=preferences.findById(userId).orElseGet(NotificationPreference::new);p.setUser(user);p.setUserId(userId);p.setInAppEnabled(d.inAppEnabled());p.setEmailEnabled(d.emailEnabled());if(d.telegramEnabled()&&p.getTelegramChatId()==null)throw new NotificationBusinessException("Сначала подключите Telegram через одноразовую ссылку");p.setTelegramEnabled(d.telegramEnabled());p.setTaskAssigned(d.taskAssigned());p.setDeadlineWarning(d.deadlineWarning());p.setTaskOverdue(d.taskOverdue());p.setQualityIncident(d.qualityIncident());p.setStockWarning(d.stockWarning());return dto(preferences.save(p));}
    private NotificationDto dto(Notification n){return new NotificationDto(n.getId(),n.getType(),n.getTitle(),n.getMessage(),n.getResourceType(),n.getResourceId(),n.getReadAt(),n.getCreatedAt());}
    private NotificationPreferenceDto dto(NotificationPreference p){return new NotificationPreferenceDto(p.isInAppEnabled(),p.isEmailEnabled(),p.isTelegramEnabled(),p.getTelegramChatId(),p.isTaskAssigned(),p.isDeadlineWarning(),p.isTaskOverdue(),p.isQualityIncident(),p.isStockWarning());}
}
