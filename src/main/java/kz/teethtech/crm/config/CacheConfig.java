package kz.teethtech.crm.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

@Configuration
@Slf4j
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
public class CacheConfig implements CachingConfigurer {

    private final RedisConnectionFactory connectionFactory;
    private final Duration analyticsTtl;

    public CacheConfig(
            RedisConnectionFactory connectionFactory,
            @Value("${spring.cache.redis.time-to-live:15m}") Duration analyticsTtl
    ) {
        this.connectionFactory = connectionFactory;
        this.analyticsTtl = analyticsTtl;
    }

    @Bean
    @Primary
    @Override
    public CacheManager cacheManager() {
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()))
                .entryTtl(analyticsTtl)
                .prefixCacheNameWith("teethtech:");

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .withCacheConfiguration("analyticsCache", defaults)
                .transactionAware()
                .build();
    }

    /** Аналитика продолжает работать из PostgreSQL, если Redis временно недоступен. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                log.warn("Redis cache GET failed: cache={} key={} reason={}", cache.getName(), key, exception.getMessage());
                log.debug("Redis cache GET stacktrace: cache={} key={}", cache.getName(), key, exception);
            }

            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
                log.warn("Redis cache PUT failed: cache={} key={} reason={}", cache.getName(), key, exception.getMessage());
                log.debug("Redis cache PUT stacktrace: cache={} key={}", cache.getName(), key, exception);
            }

            @Override
            public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
                log.warn("Redis cache EVICT failed: cache={} key={} reason={}", cache.getName(), key, exception.getMessage());
                log.debug("Redis cache EVICT stacktrace: cache={} key={}", cache.getName(), key, exception);
            }

            @Override
            public void handleCacheClearError(RuntimeException exception, Cache cache) {
                log.warn("Redis cache CLEAR failed: cache={} reason={}", cache.getName(), exception.getMessage());
                log.debug("Redis cache CLEAR stacktrace: cache={}", cache.getName(), exception);
            }
        };
    }
}
