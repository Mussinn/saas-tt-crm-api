package kz.teethtech.crm.domain.order.listener;

import kz.teethtech.crm.domain.analytics.dto.DashboardEventDto;
import kz.teethtech.crm.domain.order.dto.OrderCreatedEvent;
import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TaskStatusWebSocketListenerTest {

    private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    private final CacheManager cacheManager = mock(CacheManager.class);
    private final Cache cache = mock(Cache.class);
    private final TaskStatusWebSocketListener listener = new TaskStatusWebSocketListener(messagingTemplate, cacheManager);

    TaskStatusWebSocketListenerTest() {
        org.mockito.Mockito.when(cacheManager.getCache("analyticsCache")).thenReturn(cache);
    }

    @Test
    void sendsTaskStatusChangeToDashboardTopic() {
        OrderTask task = new OrderTask();
        task.setId(UUID.randomUUID());

        listener.handleTaskStatusChanged(new OrderTaskStatusChangedEvent(
                task, "TODO", "IN_PROGRESS", UUID.randomUUID(), null));

        assertMessage("TASK_UPDATED", task.getId(), "IN_PROGRESS");
    }

    @Test
    void sendsOrderCreationToDashboardTopic() {
        Order order = new Order();
        order.setId(UUID.randomUUID());

        listener.handleOrderCreated(new OrderCreatedEvent(order, UUID.randomUUID()));

        assertMessage("ORDER_CREATED", order.getId(), null);
    }

    private void assertMessage(String eventType, UUID entityId, String statusCode) {
        ArgumentCaptor<DashboardEventDto> eventCaptor = ArgumentCaptor.forClass(DashboardEventDto.class);
        verify(messagingTemplate).convertAndSend(
                org.mockito.ArgumentMatchers.eq("/topic/dashboard"), eventCaptor.capture());

        DashboardEventDto event = eventCaptor.getValue();
        assertThat(event.eventType()).isEqualTo(eventType);
        assertThat(event.entityId()).isEqualTo(entityId);
        assertThat(event.statusCode()).isEqualTo(statusCode);
        verify(cache).evict("dashboard");
    }
}
