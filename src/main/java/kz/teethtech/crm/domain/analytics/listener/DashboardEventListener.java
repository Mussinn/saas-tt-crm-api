package kz.teethtech.crm.domain.analytics.listener;

import kz.teethtech.crm.domain.analytics.dto.DashboardEventDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.websocket", name = "enabled", havingValue = "true")
public class DashboardEventListener {

    private final SimpMessagingTemplate messagingTemplate;
    private final CacheManager cacheManager;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDashboardEvent(DashboardEventDto event) {
        log.info("Отправка события WebSocket в /topic/dashboard: {}", event);

        var cache = cacheManager.getCache("analyticsCache");
        if (cache != null) {
            cache.evict("dashboard");
        }

        try {
            messagingTemplate.convertAndSend("/topic/dashboard", event);
        } catch (Exception e) {
            log.error("Ошибка при отправке WebSocket сообщения в dashboard", e);
        }
    }
}
