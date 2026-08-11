package kz.teethtech.crm.domain.analytics.service;

import kz.teethtech.crm.domain.analytics.dto.DashboardAnalyticsDto;
import kz.teethtech.crm.domain.analytics.dto.DashboardFilterDto;
import kz.teethtech.crm.domain.analytics.dto.MaterialShareProjection;
import kz.teethtech.crm.domain.analytics.dto.StageLoadProjection;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServicesTest {

    @Mock private OrderRepository orderRepository;
    @Mock private OrderTaskRepository orderTaskRepository;
    @Mock private OrderStatusRepository orderStatusRepository;
    @Mock private kz.teethtech.crm.infrastructure.tenant.OrganizationContext organizationContext;

    @InjectMocks private AnalyticsService analyticsService;
    @InjectMocks private OrderTaskDashboardService dashboardService;

    @Test
    void getDashboardAnalyticsMapsMetrics() {
        UUID organizationId = UUID.randomUUID();
        when(organizationContext.getCurrentOrganizationId()).thenReturn(organizationId);
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("inprogress", 5);
        metrics.put("overdue", 2);
        metrics.put("avgdays", 3.5);
        metrics.put("completedthismonth", 10);
        metrics.put("paidorderscount", 4);
        metrics.put("unpaidorderscount", 6);
        metrics.put("totalorderscount", 10);
        when(orderRepository.getBaseAnalyticsMetrics(organizationId)).thenReturn(metrics);
        when(orderRepository.getStageLoads(organizationId)).thenReturn(List.of(new StageLoadProjection() {
            public String getStatusName() { return "Гипсовка"; }
            public Long getOrderCount() { return 3L; }
        }));
        when(orderRepository.getMaterialShares(organizationId)).thenReturn(List.of(new MaterialShareProjection() {
            public String getMaterialName() { return "Zr"; }
            public Long getUsageCount() { return 7L; }
        }));

        DashboardAnalyticsDto dto = analyticsService.getDashboardAnalytics();
        assertThat(dto.inProgressCount()).isEqualTo(5);
        assertThat(dto.overdueCount()).isEqualTo(2);
        assertThat(dto.stageLoads()).containsEntry("Гипсовка", 3L);
        assertThat(dto.materialShares()).containsEntry("Zr", 7L);
    }

    @Test
    void taskDashboardExcludesTerminalColumns() {
        when(orderTaskRepository.findAllActiveWithRelations()).thenReturn(List.of());
        OrderStatus open = new OrderStatus();
        open.setId(UUID.randomUUID());
        open.setCode("TODO");
        open.setName("New");
        open.setSortOrder(1);
        OrderStatus closed = new OrderStatus();
        closed.setId(UUID.randomUUID());
        closed.setCode("TERMINAL_FOR_TEST");
        closed.setTerminal(true);
        closed.setName("Done");
        closed.setSortOrder(99);
        when(orderStatusRepository.findAllByOrderBySortOrderAsc()).thenReturn(List.of(open, closed));
        when(orderTaskRepository.countCompletedTasks()).thenReturn(0L);
        when(orderTaskRepository.findRecentCompletedWithRelations(any())).thenReturn(List.of());

        var dashboard = dashboardService.getDashboard(new DashboardFilterDto(null, null, null));
        assertThat(dashboard.columns()).hasSize(1);
        assertThat(dashboard.columns().get(0).statusCode()).isEqualTo("TODO");
    }
}
