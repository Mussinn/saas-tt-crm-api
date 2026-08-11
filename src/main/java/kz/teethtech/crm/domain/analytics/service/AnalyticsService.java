package kz.teethtech.crm.domain.analytics.service;

import kz.teethtech.crm.domain.analytics.dto.DashboardAnalyticsDto;
import kz.teethtech.crm.domain.analytics.dto.MaterialShareProjection;
import kz.teethtech.crm.domain.analytics.dto.StageLoadProjection;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import kz.teethtech.crm.infrastructure.tenant.OrganizationContext;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {
    private final OrganizationContext organizationContext;

    private final OrderRepository orderRepository;

    @Cacheable(value = "analyticsCache", key = "'dashboard:' + @securityOrganizationContext.currentOrganizationId")
    public DashboardAnalyticsDto getDashboardAnalytics() {
        log.info("Кэш в Redis пуст! Считаем аналитику напрямую из базы через SQL...");
        return calculateHeavyAnalytics();
    }

    // Tenant-specific cache refresh is performed lazily on authenticated requests. A global
    // scheduler has no safe organization context and must never calculate cross-tenant data.
    public DashboardAnalyticsDto refreshAnalyticsCache() {
        log.info("15 минут прошло. Пересчитываем тяжелую аналитику по расписанию и обновляем Redis...");
        try {
            return calculateHeavyAnalytics();
        } catch (Exception e) {
            log.error("Ошибка при плановом перерасчете аналитики в Redis: ", e);
            throw e;
        }
    }

    private DashboardAnalyticsDto calculateHeavyAnalytics() {
        log.debug("Выполнение агрегатных SQL запросов к PostgreSQL...");

        // 1. Получаем ВСЕ базовые метрики за один проход по БД
        var organizationId = organizationContext.getCurrentOrganizationId();
        Map<String, Object> baseMetrics = orderRepository.getBaseAnalyticsMetrics(organizationId);

        // Извлекаем данные из Map (PostgreSQL возвращает типы в зависимости от драйвера, кастуем безопасно)
        long inProgress = ((Number) baseMetrics.getOrDefault("inprogress", 0)).longValue();
        long overdue = ((Number) baseMetrics.getOrDefault("overdue", 0)).longValue();
        double avgDays = ((Number) baseMetrics.getOrDefault("avgdays", 0.0)).doubleValue();

        long completedThisMonth = ((Number) baseMetrics.getOrDefault("completedthismonth", 0)).longValue();
        long paidOrdersCount = ((Number) baseMetrics.getOrDefault("paidorderscount", 0)).longValue();
        long unpaidOrdersCount = ((Number) baseMetrics.getOrDefault("unpaidorderscount", 0)).longValue();
        long totalOrdersCount = ((Number) baseMetrics.getOrDefault("totalorderscount", 0)).longValue();

        // Тренды (пока оставляем 0, в будущем можно добавить аналогичный запрос за прошлый месяц)
        int completedPercentageChange = 0;
        int inProgressChange = 0;
        int overdueChange = 0;
        int averageDaysChange = 0;

        // 2. Агрегация данных для столбчатого графика "Нагрузка по этапам"
        List<StageLoadProjection> stageProjections = orderRepository.getStageLoads(organizationId);
        Map<String, Long> stageLoads = stageProjections.stream()
                .collect(Collectors.toMap(
                        StageLoadProjection::getStatusName,
                        projection -> projection.getOrderCount() != null ? projection.getOrderCount() : 0L,
                        (oldValue, newValue) -> oldValue,
                        LinkedHashMap::new // Сохраняет ORDER BY os.sort_order из SQL
                ));

        // 3. Агрегация данных для кругового графика "Доля материалов"
        List<MaterialShareProjection> materialProjections = orderRepository.getMaterialShares(organizationId);
        Map<String, Long> materialShares = materialProjections.stream()
                .collect(Collectors.toMap(
                        MaterialShareProjection::getMaterialName,
                        projection -> projection.getUsageCount() != null ? projection.getUsageCount() : 0L,
                        (oldValue, newValue) -> oldValue,
                        LinkedHashMap::new // Сохраняет ORDER BY usageCount DESC
                ));

        log.debug("Агрегация завершена успешно. Формируем DashboardAnalyticsDto.");

        return new DashboardAnalyticsDto(
                completedThisMonth, completedPercentageChange,
                inProgress, inProgressChange,
                overdue, overdueChange,
                avgDays, averageDaysChange,
                paidOrdersCount, unpaidOrdersCount, totalOrdersCount,
                stageLoads,
                materialShares
        );
    }
}
