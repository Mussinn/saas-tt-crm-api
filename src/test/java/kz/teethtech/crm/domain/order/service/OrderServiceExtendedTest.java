package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import kz.teethtech.crm.domain.dictionary.entity.Color;
import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.order.dto.OrderCreateRequestDto;
import kz.teethtech.crm.domain.order.dto.OrderListResponseDto;
import kz.teethtech.crm.domain.order.dto.OrderTaskCreateRequestDto;
import kz.teethtech.crm.domain.order.dto.OrderUpdateRequestDto;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.enums.AssignmentMode;
import kz.teethtech.crm.domain.order.exception.InvalidToothNumberException;
import kz.teethtech.crm.domain.order.exception.OrderNotFoundException;
import kz.teethtech.crm.domain.order.mapper.OrderMapper;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import kz.teethtech.crm.domain.warehouse.service.StockService;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import kz.teethtech.crm.domain.workflow.repository.WorkflowStepRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceExtendedTest {

    @Mock private ClinicUserCardRepository clinicUserCardRepository;
    @Mock private ClinicRepository clinicRepository;
    @Mock private OrderStatusRepository orderStatusRepository;
    @Mock private WorkflowStepRepository workflowStepRepository;
    @Mock private WorkTypeRepository workTypeRepository;
    @Mock private MaterialRepository materialRepository;
    @Mock private ColorRepository colorRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private StockService stockService;
    @Mock private TaskStatusAssignmentService taskStatusAssignmentService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private CacheManager cacheManager;
    @Mock private OrderMapper orderMapper;
    @Mock private Cache analyticsCache;

    @InjectMocks
    private OrderService orderService;

    private UUID clinicId;
    private Clinic clinic;

    @BeforeEach
    void setUp() {
        clinicId = UUID.randomUUID();
        clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Clinic");
    }

    @Test
    void createOrderWithTaskPublishesReservationEventAndAppliesAssignment() {
        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        stubCards();

        UUID workTypeId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID colorId = UUID.randomUUID();
        UUID nomenclatureId = UUID.randomUUID();

        WorkType workType = new WorkType();
        workType.setId(workTypeId);
        workType.setName("Физ");
        workType.setCode("PHYSICAL");

        Nomenclature nomenclature = new Nomenclature();
        nomenclature.setId(nomenclatureId);

        Material material = new Material();
        material.setId(materialId);
        material.setNomenclature(nomenclature);

        Color color = new Color();
        color.setId(colorId);
        color.setCode("A1");

        when(workTypeRepository.findAllById(any())).thenReturn(List.of(workType));
        when(materialRepository.findAllByIdInAndIsActiveTrueAndDeletedAtIsNull(any())).thenReturn(List.of(material));
        when(colorRepository.findAllById(any())).thenReturn(List.of(color));

        OrderStatus todo = new OrderStatus();
        todo.setCode("INITIAL_FOR_TEST");
        todo.setInitial(true);
        when(workflowStepRepository.findInitialStatuses(workTypeId)).thenReturn(List.of(todo));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(UUID.randomUUID());
            o.getTasks().forEach(t -> t.setId(UUID.randomUUID()));
            return o;
        });
        when(cacheManager.getCache("analyticsCache")).thenReturn(analyticsCache);

        OrderCreateRequestDto dto = new OrderCreateRequestDto(
                clinicId, "Иван Иванов", "Петр Петров", LocalDate.now().plusDays(3),
                null, null, "c",
                List.of(new OrderTaskCreateRequestDto(
                        workTypeId, 2, List.of(11, 21), null, colorId, List.of(materialId),
                        new BigDecimal("100.00"), BigDecimal.TEN, AssignmentMode.AUTO, null
                ))
        );

        OrderListResponseDto result = orderService.createOrder(dto);
        assertThat(result.orderNumber()).startsWith("ORD-");
        verify(stockService, never()).writeOff(any(), any(), anyString(), any());
        verify(taskStatusAssignmentService).applyAssignmentPlan(any(), eq(AssignmentMode.AUTO), eq(null));
        verify(eventPublisher).publishEvent(any(kz.teethtech.crm.domain.order.dto.OrderCreatedEvent.class));
    }

    @Test
    void createOrderRejectsInvalidTooth() {
        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        stubCards();

        UUID workTypeId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID colorId = UUID.randomUUID();
        WorkType wt = new WorkType();
        wt.setId(workTypeId);
        Material m = new Material();
        m.setId(materialId);
        Color c = new Color();
        c.setId(colorId);
        when(workTypeRepository.findAllById(any())).thenReturn(List.of(wt));
        when(materialRepository.findAllByIdInAndIsActiveTrueAndDeletedAtIsNull(any())).thenReturn(List.of(m));
        when(colorRepository.findAllById(any())).thenReturn(List.of(c));

        OrderCreateRequestDto dto = new OrderCreateRequestDto(
                clinicId, "Иван Иванов", "Петр Петров", LocalDate.now().plusDays(1),
                null, null, null,
                List.of(new OrderTaskCreateRequestDto(
                        workTypeId, 1, List.of(99), null, colorId, List.of(materialId),
                        BigDecimal.ONE, BigDecimal.ZERO, null, null
                ))
        );

        assertThatThrownBy(() -> orderService.createOrder(dto))
                .isInstanceOf(InvalidToothNumberException.class);
    }

    @Test
    void checkAndCloseOrderWhenAllTasksTerminal() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setId(orderId);
        order.setActive(true);

        OrderStatus closed = new OrderStatus();
        closed.setCode("TERMINAL_FOR_TEST");
        closed.setTerminal(true);
        OrderTask task = new OrderTask();
        task.setStatus(closed);
        order.setTasks(new ArrayList<>(List.of(task)));

        when(orderRepository.findForCompletionUpdate(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.hasUnfinishedTasks(orderId)).thenReturn(false);
        when(orderRepository.hasTasksWithoutFinalizedMaterials(orderId)).thenReturn(false);
        when(cacheManager.getCache("analyticsCache")).thenReturn(analyticsCache);

        orderService.checkAndCloseOrderIfAllTasksCompleted(orderId);

        assertThat(order.isActive()).isFalse();
        assertThat(order.getCompletedAt()).isNotNull();
        verify(orderRepository).save(order);
        verify(eventPublisher).publishEvent(new kz.teethtech.crm.domain.order.dto.OrderCompletedEvent(orderId));
    }

    @Test
    void checkAndCloseDoesNothingIfUnfinishedTasksRemain() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setId(orderId);
        order.setActive(true);
        OrderStatus open = new OrderStatus();
        open.setCode("PLASTERING");
        OrderTask task = new OrderTask();
        task.setStatus(open);
        order.setTasks(new ArrayList<>(List.of(task)));
        when(orderRepository.findForCompletionUpdate(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.hasUnfinishedTasks(orderId)).thenReturn(true);

        orderService.checkAndCloseOrderIfAllTasksCompleted(orderId);
        assertThat(order.isActive()).isTrue();
        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkAndCloseDoesNothingUntilEveryTaskMaterialCostIsFinalized() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        order.setId(orderId);
        order.setActive(true);
        when(orderRepository.findForCompletionUpdate(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.hasUnfinishedTasks(orderId)).thenReturn(false);
        when(orderRepository.hasTasksWithoutFinalizedMaterials(orderId)).thenReturn(true);

        orderService.checkAndCloseOrderIfAllTasksCompleted(orderId);

        assertThat(order.isActive()).isTrue();
        verify(orderRepository, never()).save(any());
    }

    @Test
    void deleteUpdateAndListOrders() {
        UUID id = UUID.randomUUID();
        Order order = new Order();
        order.setId(id);
        order.setActive(true);
        order.setOrderNumber("ORD-1");
        order.setTasks(new ArrayList<>());
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));
        when(cacheManager.getCache("analyticsCache")).thenReturn(analyticsCache);

        orderService.deleteById(id);
        assertThat(order.isActive()).isFalse();
        verify(orderRepository).delete(order);

        orderService.updateStatus(id);
        assertThat(order.isActive()).isFalse();

        orderService.update(id, new OrderUpdateRequestDto(LocalDate.now(), "x"));
        verify(orderMapper).updateEntityFromDto(any(), eq(order));

        when(orderRepository.findAllActiveWithRelations(any()))
                .thenReturn(new SliceImpl<>(List.of(order), PageRequest.of(0, 10), false));
        assertThat(orderService.getAllActiveOrder(PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void notFoundThrows() {
        UUID id = UUID.randomUUID();
        when(orderRepository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> orderService.deleteById(id))
                .isInstanceOf(OrderNotFoundException.class);
    }

    private void stubCards() {
        ClinicUserCard patient = new ClinicUserCard();
        patient.setFullName("Иван Иванов");
        patient.setClinic(clinic);
        ClinicUserCard doctor = new ClinicUserCard();
        doctor.setFullName("Петр Петров");
        when(clinicUserCardRepository.findByFullNameAndRoleAndClinicId(eq("Иван Иванов"), eq("patient"), eq(clinicId)))
                .thenReturn(Optional.of(patient));
        when(clinicUserCardRepository.findByFullNameAndRoleAndClinicId(eq("Петр Петров"), eq("doctor"), eq(clinicId)))
                .thenReturn(Optional.of(doctor));
    }
}
