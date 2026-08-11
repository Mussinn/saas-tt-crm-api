package kz.teethtech.crm.domain.warehouse.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import kz.teethtech.crm.domain.order.dto.OrderCancelledEvent;
import kz.teethtech.crm.domain.order.dto.OrderCompletedEvent;
import kz.teethtech.crm.domain.order.dto.OrderCreatedEvent;
import kz.teethtech.crm.domain.warehouse.service.StockReserveService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderStockEventListener {

    private final StockReserveService stockReserveService;

    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        try {
            stockReserveService.reserveForOrder(event.order());
        } catch (Exception e) {
            log.error("Критическая ошибка при расчете резервов для созданного ордера №{}: ",
                    event.order().getOrderNumber(), e);
            // При необходимости можно прокидывать ошибку выше, чтобы транзакция создания заказа упала (Rollback)
            throw e;
        }
    }

    @EventListener
    public void onOrderCompleted(OrderCompletedEvent event) {
        try {
            stockReserveService.executeWriteOffAndReleaseReserve(event.orderId());
        } catch (Exception e) {
            log.error("Не удалось списать материалы для закрытого ордера {}: ", event.orderId(), e);
            throw e;
        }
    }

    @EventListener
    public void onOrderCancelled(OrderCancelledEvent event) {
        try {
            stockReserveService.cancelReserve(event.orderId());
        } catch (Exception e) {
            log.error("Ошибка при удалении резервов отмененного ордера {}: ", event.orderId(), e);
        }
    }
}