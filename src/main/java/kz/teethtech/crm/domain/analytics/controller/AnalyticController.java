package kz.teethtech.crm.domain.analytics.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.teethtech.crm.domain.analytics.dto.DashboardAnalyticsDto;
import kz.teethtech.crm.domain.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("analytics")
@Tag(name = "3. Аналитика и Дашборды", description = "Просмотр бизнес-метрик лаборатории")
@SecurityRequirement(name = "Bearer Authentication")
public class AnalyticController {

    private final AnalyticsService analyticsService;

    @GetMapping("tasks/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Получить данные главного дашборда", description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\nМетод закеширован. Возвращает финансовые и операционные метрики.")
    public ResponseEntity<DashboardAnalyticsDto> getDashboard() {
        return ResponseEntity.ok(analyticsService.getDashboardAnalytics());
    }
}

