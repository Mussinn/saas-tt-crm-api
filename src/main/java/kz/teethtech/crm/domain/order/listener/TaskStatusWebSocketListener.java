package kz.teethtech.crm.domain.order.listener;

import kz.teethtech.crm.domain.analytics.dto.DashboardEventDto;
import kz.teethtech.crm.domain.order.dto.OrderCreatedEvent;
import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.websocket", name = "enabled", havingValue = "true")
public class TaskStatusWebSocketListener {

    private final SimpMessagingTemplate messagingTemplate;
    private final CacheManager cacheManager;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleTaskStatusChanged(OrderTaskStatusChangedEvent event) {
        evictAnalytics();
        DashboardEventDto dto = new DashboardEventDto(
                "TASK_UPDATED",
                event.task().getId(),
                event.newStatusCode()
        );
        messagingTemplate.convertAndSend("/topic/dashboard", dto);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCreated(OrderCreatedEvent event) {
        evictAnalytics();
        messagingTemplate.convertAndSend("/topic/dashboard", new DashboardEventDto(
                "ORDER_CREATED",
                event.order().getId(),
                null
        ));
    }

    private void evictAnalytics() {
        var cache = cacheManager.getCache("analyticsCache");
        if (cache != null) {
            cache.evict("dashboard");
        }
    }
}
