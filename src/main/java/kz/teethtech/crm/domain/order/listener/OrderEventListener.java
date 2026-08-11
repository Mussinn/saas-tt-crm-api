package kz.teethtech.crm.domain.order.listener;

import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import kz.teethtech.crm.domain.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventListener {

    private final OrderService orderService;

    @EventListener
    public void handleOrderTaskStatusChanged(OrderTaskStatusChangedEvent event) {
        log.info("Получено событие изменения статуса таски. Задача: {}, Новый статус: {}",
                event.task().getId(), event.newStatusCode());

        if (event.task().getStatus() != null && event.task().getStatus().isTerminal()) {
            orderService.checkAndCloseOrderIfAllTasksCompleted(event.task().getOrder().getId());
        }
    }
}
