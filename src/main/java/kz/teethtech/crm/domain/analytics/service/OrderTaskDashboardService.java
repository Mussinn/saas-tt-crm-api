package kz.teethtech.crm.domain.analytics.service;

import kz.teethtech.crm.domain.analytics.dto.DashboardFilterDto;
import kz.teethtech.crm.domain.analytics.dto.OrderTaskDashboardDto;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderTaskDashboardService {

    private final OrderTaskRepository orderTaskRepository;
    private final OrderStatusRepository orderStatusRepository;

    @Transactional(readOnly = true)
    public OrderTaskDashboardDto getDashboard(DashboardFilterDto filter) {
        List<OrderTask> activeTasks = orderTaskRepository.findAllActiveWithRelations();

        long totalTasksCount = activeTasks.size();
        long inProgressTasksCount = activeTasks.stream()
                .filter(t -> !t.getStatus().isInitial() && !t.getStatus().isTerminal() && !t.getStatus().isReview())
                .count();
        long onReviewTasksCount = activeTasks.stream()
                .filter(t -> t.getStatus().isReview())
                .count();
        long overdueTasksCount = activeTasks.stream()
                .filter(t -> t.getOrder() != null && t.getOrder().getDeadline() != null)
                .filter(t -> t.getOrder().getDeadline().isBefore(LocalDate.now()))
                .count();

        List<OrderTask> filteredActiveTasks = activeTasks.stream()
                .filter(t -> matchesFilter(t, filter))
                .toList();

        List<OrderStatus> allStatuses = orderStatusRepository.findAllByOrderBySortOrderAsc();

        Map<String, List<OrderTaskDashboardDto.DashboardTaskCardDto>> groupedCards = filteredActiveTasks.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getStatus().getCode(),
                        Collectors.mapping(this::mapToCardDto, Collectors.toList())
                ));

        List<OrderTaskDashboardDto.DashboardColumnDto> columns = allStatuses.stream()
                .filter(status -> !status.isTerminal())
                .map(status -> {
                    List<OrderTaskDashboardDto.DashboardTaskCardDto> cards = groupedCards.getOrDefault(status.getCode(), List.of());
                    return new OrderTaskDashboardDto.DashboardColumnDto(
                            status.getCode(),
                            status.getName(),
                            cards.size(),
                            cards
                    );
                })
                .toList();

        long totalCompletedCount = orderTaskRepository.countCompletedTasks();
        List<OrderTask> completedTasks = orderTaskRepository.findRecentCompletedWithRelations(PageRequest.of(0, 6));

        List<OrderTaskDashboardDto.CompletedTaskDto> recentCompleted = completedTasks.stream()
                .map(t -> new OrderTaskDashboardDto.CompletedTaskDto(
                        t.getId(),
                        t.getOrder() != null ? t.getOrder().getOrderNumber() : "-",
                        t.getOrder() != null && t.getOrder().getPatientCard() != null ? t.getOrder().getPatientCard().getFullName() : "-",
                        t.getWorkType() != null ? t.getWorkType().getName() : "-",
                        t.getDentalTechnician() != null ? t.getDentalTechnician().getName() : "Не назначен",
                        t.getUpdatedAt()
                ))
                .toList();

        return new OrderTaskDashboardDto(
                totalTasksCount,
                inProgressTasksCount,
                onReviewTasksCount,
                overdueTasksCount,
                columns,
                totalCompletedCount,
                recentCompleted
        );
    }

    private boolean matchesFilter(OrderTask task, DashboardFilterDto filter) {
        if (filter == null) return true;

        if (filter.statusId() != null && task.getStatus() != null && !filter.statusId().equals(task.getStatus().getId())) {
            return false;
        }

        if (filter.workTypeCode() != null && task.getWorkType() != null && !filter.workTypeCode().equalsIgnoreCase(task.getWorkType().getCode())) {
            return false;
        }

        if (filter.search() != null && !filter.search().isBlank()) {
            String query = filter.search().trim().toLowerCase();
            String orderNum = (task.getOrder() != null && task.getOrder().getOrderNumber() != null)
                    ? task.getOrder().getOrderNumber().toLowerCase() : "";
            String patient = (task.getOrder() != null && task.getOrder().getPatientCard() != null)
                    ? task.getOrder().getPatientCard().getFullName().toLowerCase() : "";
            String doctor = (task.getOrder() != null && task.getOrder().getDoctorCard() != null)
                    ? task.getOrder().getDoctorCard().getFullName().toLowerCase() : "";
            String workType = task.getWorkType() != null
                    ? task.getWorkType().getName().toLowerCase() : "";

            return orderNum.contains(query) || patient.contains(query) || doctor.contains(query) || workType.contains(query);
        }

        return true;
    }

    private OrderTaskDashboardDto.DashboardTaskCardDto mapToCardDto(OrderTask task) {
        LocalDate deadline = task.getOrder() != null ? task.getOrder().getDeadline() : null;
        boolean isOverdue = deadline != null && deadline.isBefore(LocalDate.now());

        return new OrderTaskDashboardDto.DashboardTaskCardDto(
                task.getId(),
                task.getOrder() != null ? task.getOrder().getId() : null,
                task.getOrder() != null ? task.getOrder().getOrderNumber() : "-",
                task.getOrder() != null && task.getOrder().getPatientCard() != null ? task.getOrder().getPatientCard().getFullName() : "-",
                task.getOrder() != null && task.getOrder().getDoctorCard() != null && task.getOrder().getDoctorCard().getClinic() != null ? task.getOrder().getDoctorCard().getClinic().getName() : "-",
                task.getOrder() != null && task.getOrder().getDoctorCard() != null ? task.getOrder().getDoctorCard().getFullName() : "-",
                task.getWorkType() != null ? task.getWorkType().getName() : "-",
                task.getMaterials().stream().map(m -> m.getId()).toList(),
                task.getMaterials().stream().map(m -> m.getName()).sorted().toList(),
                task.getColor() != null ? task.getColor().getCode() : "-",
                task.getQuantity(),
                new ArrayList<>(task.getToothNumbers()),
                task.getDentalTechnician() != null ? task.getDentalTechnician().getName() : "Не назначен",
                deadline,
                isOverdue
        );
    }
}
