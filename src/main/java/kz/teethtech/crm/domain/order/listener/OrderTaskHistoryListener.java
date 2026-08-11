package kz.teethtech.crm.domain.order.listener;

import kz.teethtech.crm.domain.order.enums.TaskFieldName;
import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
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
public class OrderTaskHistoryListener {

    private final OrderTaskHistoryService orderTaskHistoryService;

    @EventListener
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderTaskStatusChange(OrderTaskStatusChangedEvent event) {
        log.info("Событие перехвачено. Записываем историю для задачи: {}", event.task().getId());

        orderTaskHistoryService.saveHistory(
                event.task(),
                TaskFieldName.STATUS.name(),
                event.oldStatusCode(),
                event.newStatusCode(),
                event.changedByUserId(),
                event.comment()
        );
    }
}