package kz.teethtech.crm.domain.order.listener;

import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.enums.TaskFieldName;
import kz.teethtech.crm.domain.order.dto.OrderCreatedEvent;
import kz.teethtech.crm.domain.order.service.OrderTaskHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderHistoryListener {

    private final OrderTaskHistoryService orderTaskHistoryService;

    @EventListener
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Заказ {} успешно создан. Логируем первичную историю для его задач...", event.order().getOrderNumber());

        for (OrderTask task : event.order().getTasks()) {

            orderTaskHistoryService.saveHistory(
                    task,
                    TaskFieldName.STATUS.name(),
                    null,
                    task.getStatus().getCode(),
                    event.createdByUserId(),
                    "Первичное создание задачи при оформлении заказа"
            );
        }

        log.info("Первичная история для всех задач заказа успешно записана.");
    }
}
