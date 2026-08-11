package kz.teethtech.crm.domain.warehouse.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.TimeUnit;

@Configuration
public class WarehouseCacheConfig {

    @Bean("warehouseCacheManager")
    public CacheManager warehouseCacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager("warehouseLockStatus");
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(2, TimeUnit.SECONDS)
                .maximumSize(10));
        return manager;
    }
}