package kz.teethtech.crm.domain.notification.service;

import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import kz.teethtech.crm.domain.notification.dto.NotificationOutboxPayload;
import kz.teethtech.crm.shared.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class TaskNotificationListener {
    private final OutboxService outbox;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void changed(OrderTaskStatusChangedEvent event) {
        var user = event.task().getDentalTechnician();
        if (user != null && !user.getId().equals(event.changedByUserId())) {
            outbox.enqueue("NOTIFICATION", "TASK", event.task().getId(),
                    new NotificationOutboxPayload(user.getId(), "TASK_ASSIGNED", "Назначена задача",
                            "Задача перешла в статус " + event.newStatusCode(), "TASK", event.task().getId()));
        }
    }
}
