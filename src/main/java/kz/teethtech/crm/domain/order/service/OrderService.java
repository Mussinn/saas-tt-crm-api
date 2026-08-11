package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.analytics.dto.DashboardEventDto;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.clinic.enums.ClinicUserCardRole;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import kz.teethtech.crm.domain.dictionary.entity.Color;
import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.order.dto.*;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;
import kz.teethtech.crm.domain.order.exception.InvalidToothNumberException;
import kz.teethtech.crm.domain.order.exception.OrderNotFoundException;
import kz.teethtech.crm.domain.order.mapper.OrderMapper;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusNotFoundException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import kz.teethtech.crm.shared.entity.BaseEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final ClinicUserCardRepository clinicUserCardRepository;
    private final WorkTypeRepository workTypeRepository;
    private final MaterialRepository materialRepository;
    private final ColorRepository colorRepository;
    private final OrderRepository orderRepository;
    private final ClinicRepository clinicRepository;
    private final WorkflowStepRepository workflowStepRepository;

    private final TaskStatusAssignmentService taskStatusAssignmentService;
    private final ApplicationEventPublisher eventPublisher;
    private final CacheManager cacheManager;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderListResponseDto update(UUID id, OrderUpdateRequestDto orderUpdateRequestDto) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        orderMapper.updateEntityFromDto(orderUpdateRequestDto, order);
        eventPublisher.publishEvent(new DashboardEventDto("ORDER_UPDATED", order.getId(), null));
        return this.mapToResponse(order);
    }

    @Transactional
    public void deleteById(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        order.setActive(false);
        orderRepository.delete(order);

        evictAnalyticsCache();
        eventPublisher.publishEvent(new OrderCancelledEvent(order.getId()));
        eventPublisher.publishEvent(new DashboardEventDto("ORDER_DELETED", order.getId(), null));
    }

    @Transactional
    public void checkAndCloseOrderIfAllTasksCompleted(UUID orderId) {
        // Блокировка заказа сериализует одновременное завершение нескольких его задач.
        Order order = orderRepository.findForCompletionUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        boolean hasUnfinishedTasks = orderRepository.hasUnfinishedTasks(orderId);
        boolean hasUnfinalizedMaterialCosts = orderRepository.hasTasksWithoutFinalizedMaterials(orderId);

        if (!hasUnfinishedTasks && !hasUnfinalizedMaterialCosts && order.isActive()) {
            order.setActive(false);
            order.setCompletedAt(OffsetDateTime.now());
            orderRepository.save(order);

            evictAnalyticsCache();
            eventPublisher.publishEvent(new OrderCompletedEvent(order.getId()));
        }
    }

    @Transactional(readOnly = true)
    public Slice<OrderListResponseDto> getAllActiveOrder(Pageable pageable) {
        return orderRepository.findAllActiveWithRelations(pageable)
                .map(this::mapToResponse);
    }

    @Transactional
    public void updateStatus(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        order.setActive(false);

        evictAnalyticsCache();
        eventPublisher.publishEvent(new OrderCancelledEvent(order.getId()));
    }

    @Transactional
    public OrderListResponseDto createOrder(OrderCreateRequestDto dto) {
        Clinic clinic = clinicRepository.findById(dto.clinicId())
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Клиника не найдена", dto.clinicId()));

        ClinicUserCard patient = getOrCreateUserCard(dto.patientFullName(), ClinicUserCardRole.PATIENT, clinic);
        ClinicUserCard doctor = getOrCreateUserCard(dto.doctorFullName(), ClinicUserCardRole.DOCTOR, clinic);

        Set<UUID> workTypeIds = dto.tasks().stream().map(OrderTaskCreateRequestDto::workTypeId).collect(Collectors.toSet());
        Set<UUID> materialIds = dto.tasks().stream().flatMap(t -> t.materialIds().stream()).collect(Collectors.toSet());
        Set<UUID> colorIds = dto.tasks().stream().map(OrderTaskCreateRequestDto::colorId).collect(Collectors.toSet());

        Map<UUID, WorkType> workTypeMap = this.toMap(workTypeRepository.findAllById(workTypeIds));
        Map<UUID, Material> materialMap = this.toMap(
                materialRepository.findAllByIdInAndIsActiveTrueAndDeletedAtIsNull(materialIds));
        Map<UUID, Color> colorMap = this.toMap(colorRepository.findAllById(colorIds));

        Order order = new Order();
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setPatientCard(patient);
        order.setDoctorCard(doctor);
        order.setDeadline(dto.deadline());
        order.setComment(dto.comment());

        BigDecimal totalOrderAmount = BigDecimal.ZERO;

        for (OrderTaskCreateRequestDto taskDto : dto.tasks()) {
            validateTeeth(taskDto.toothNumbers());

            OrderTask task = new OrderTask();
            task.setOrder(order);
            WorkType workType = getOrThrow(workTypeMap, taskDto.workTypeId(), "Вид работы");
            task.setWorkType(workType);
            task.setMaterials(resolveMaterials(taskDto.materialIds(), materialMap));
            task.setColor(getOrThrow(colorMap, taskDto.colorId(), "Цвет"));
            task.setStatus(getInitialStatus(workType.getId()));
            task.setQuantity(taskDto.quantity());
            task.setPricePerUnit(taskDto.pricePerUnit());
            task.setDiscountPercent(taskDto.discountPercent());
            task.setToothNumbers(taskDto.toothNumbers() != null ? new ArrayList<>(taskDto.toothNumbers()) : null);

            AssignmentMode mode = taskDto.assignmentMode() != null
                    ? taskDto.assignmentMode()
                    : AssignmentMode.AUTO;
            taskStatusAssignmentService.applyAssignmentPlan(task, mode, taskDto.statusAssignees());

            totalOrderAmount = totalOrderAmount.add(calculatePrice(taskDto));
            order.getTasks().add(task);
        }

        order.setTotalAmount(totalOrderAmount);
        Order savedOrder = orderRepository.save(order);

        eventPublisher.publishEvent(new OrderCreatedEvent(savedOrder, null));
        evictAnalyticsCache();

        return mapToResponse(savedOrder);
    }

    private OrderStatus getInitialStatus(UUID workTypeId) {
        List<OrderStatus> statuses = workflowStepRepository.findInitialStatuses(workTypeId);
        if (statuses.size() != 1) {
            throw new IllegalStateException("Для вида работы " + workTypeId + " должен быть ровно один начальный статус");
        }
        return statuses.get(0);
    }

    private ClinicUserCard getOrCreateUserCard(String fullName, ClinicUserCardRole role, Clinic clinic) {
        String normalizedFullName = normalizePersonName(fullName);
        Optional<ClinicUserCard> exactMatch = clinicUserCardRepository.findByFullNameAndRoleAndClinicId(
                normalizedFullName, role.getName(), clinic.getId());
        if (exactMatch == null) {
            exactMatch = Optional.empty();
        }
        Optional<ClinicUserCard> normalizedMatch = exactMatch.isPresent()
                ? exactMatch
                : clinicUserCardRepository.findActiveByNormalizedFullName(
                        clinic.getId(), role.getName(), normalizedFullName);
        if (normalizedMatch == null) {
            normalizedMatch = Optional.empty();
        }
        return normalizedMatch
                .orElseGet(() -> {
                    ClinicUserCard newCard = new ClinicUserCard();
                    newCard.setFullName(normalizedFullName);
                    newCard.setRole(role.getName());
                    newCard.setClinic(clinic);
                    return clinicUserCardRepository.save(newCard);
                });
    }

    private String normalizePersonName(String fullName) {
        return fullName.trim().replaceAll("\\s+", " ");
    }

    private <T extends BaseEntity> Map<UUID, T> toMap(List<T> list) {
        return list.stream().collect(Collectors.toMap(BaseEntity::getId, Function.identity()));
    }

    private Set<Material> resolveMaterials(List<UUID> ids, Map<UUID, Material> materialMap) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Задача должна содержать хотя бы один материал");
        }
        LinkedHashSet<Material> result = new LinkedHashSet<>();
        for (UUID id : ids) {
            if (!result.add(getOrThrow(materialMap, id, "Материал"))) {
                throw new IllegalArgumentException("Материал не должен повторяться в одной задаче: " + id);
            }
        }
        return result;
    }

    private <T> T getOrThrow(Map<UUID, T> map, UUID id, String entityName) {
        return Optional.ofNullable(map.get(id))
                .orElseThrow(() -> new DictionaryEntityNotFoundException(entityName + " не найден", id));
    }

    private BigDecimal calculatePrice(OrderTaskCreateRequestDto dto) {
        BigDecimal quantity = BigDecimal.valueOf(dto.quantity());
        BigDecimal discount = BigDecimal.ONE.subtract(dto.discountPercent().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        return dto.pricePerUnit().multiply(quantity).multiply(discount);
    }

    private void validateTeeth(List<Integer> teeth) {
        if (teeth == null) return;
        for (int tooth : teeth) {
            if (!((tooth >= 11 && tooth <= 18) || (tooth >= 21 && tooth <= 28) ||
                    (tooth >= 31 && tooth <= 38) || (tooth >= 41 && tooth <= 48))) {
                throw new InvalidToothNumberException(tooth);
            }
        }
    }

    private void evictAnalyticsCache() {
        if (cacheManager.getCache("analyticsCache") != null) {
            cacheManager.getCache("analyticsCache").evict("dashboard");
        }
    }

    private OrderListResponseDto mapToResponse(Order order) {
        List<OrderTask> tasks = order.getTasks() != null ? order.getTasks() : List.of();

        String summaryWorkType = tasks.isEmpty()
                ? "Без задач"
                : tasks.stream()
                  .map(task -> task.getWorkType() != null ? task.getWorkType().getName() : "")
                  .filter(name -> !name.isBlank())
                  .distinct()
                  .collect(Collectors.joining(", "));

        int totalQuantity = tasks.stream()
                .mapToInt(OrderTask::getQuantity)
                .sum();

        BigDecimal pricePerUnit = tasks.isEmpty()
                ? BigDecimal.ZERO
                : tasks.get(0).getPricePerUnit();

        BigDecimal discount = tasks.isEmpty()
                ? BigDecimal.ZERO
                : tasks.get(0).getDiscountPercent();

        List<UUID> taskIds = tasks.stream()
                .map(OrderTask::getId)
                .toList();

        String patientName = order.getPatientCard() != null ? order.getPatientCard().getFullName() : "-";
        String clinicName = (order.getPatientCard() != null && order.getPatientCard().getClinic() != null)
                ? order.getPatientCard().getClinic().getName() : "-";

        return new OrderListResponseDto(
                order.getId(),
                order.getOrderNumber(),
                patientName,
                summaryWorkType,
                order.isActive(),
                totalQuantity,
                pricePerUnit,
                discount,
                order.getTotalAmount(),
                taskIds,
                clinicName
        );
    }
}
