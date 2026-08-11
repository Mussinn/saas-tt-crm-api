package kz.teethtech.crm.domain.order.listener;

import kz.teethtech.crm.domain.order.dto.OrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OrderCacheListener {

    private final CacheManager cacheManager;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void clearAnalyticsCache(OrderCreatedEvent event) {
        var cache = cacheManager.getCache("analyticsCache");
        if (cache != null) {
            cache.evict("dashboard");
        }
    }
}
