package kz.teethtech.crm.domain.order.listener;

import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.service.OrderService;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderEventListenerTest {

    @Mock private OrderService orderService;
    @InjectMocks private OrderEventListener listener;

    @Test
    void terminalTaskTriggersOrderCompletionCheck() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setId(orderId);
        OrderStatus status = new OrderStatus();
        status.setTerminal(true);
        OrderTask task = new OrderTask();
        task.setId(UUID.randomUUID());
        task.setOrder(order);
        task.setStatus(status);

        listener.handleOrderTaskStatusChanged(event(task));

        verify(orderService).checkAndCloseOrderIfAllTasksCompleted(orderId);
    }

    @Test
    void nonTerminalTaskDoesNotTriggerOrderCompletionCheck() {
        OrderStatus status = new OrderStatus();
        status.setTerminal(false);
        OrderTask task = new OrderTask();
        task.setId(UUID.randomUUID());
        task.setStatus(status);

        listener.handleOrderTaskStatusChanged(event(task));

        verify(orderService, never()).checkAndCloseOrderIfAllTasksCompleted(org.mockito.ArgumentMatchers.any());
    }

    private OrderTaskStatusChangedEvent event(OrderTask task) {
        return new OrderTaskStatusChangedEvent(task, "OLD", "NEW", UUID.randomUUID(), null);
    }
}
