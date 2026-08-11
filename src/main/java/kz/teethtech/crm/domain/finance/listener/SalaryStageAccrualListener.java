package kz.teethtech.crm.domain.finance.listener;

import kz.teethtech.crm.domain.finance.service.FlexibleSalaryService;
import kz.teethtech.crm.domain.order.dto.OrderTaskStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SalaryStageAccrualListener {
    private final FlexibleSalaryService salaryService;

    @EventListener
    public void completedStage(OrderTaskStatusChangedEvent event) {
        salaryService.recordCompletedStage(event.task().getId(), event.oldStatusCode(),
                event.newStatusCode(), event.changedByUserId(), event.comment());
    }
}
