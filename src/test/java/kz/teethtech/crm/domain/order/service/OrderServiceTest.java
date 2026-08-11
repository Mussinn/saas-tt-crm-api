package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.order.dto.OrderCreateRequestDto;
import kz.teethtech.crm.domain.order.dto.OrderListResponseDto;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.mapper.OrderMapper;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import kz.teethtech.crm.domain.warehouse.service.StockService;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private ClinicUserCardRepository clinicUserCardRepository;
    @Mock private ClinicRepository clinicRepository;
    @Mock private OrderStatusRepository orderStatusRepository;
    @Mock private WorkTypeRepository workTypeRepository;
    @Mock private MaterialRepository materialRepository;
    @Mock private ColorRepository colorRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private StockService stockService;
    @Mock private TaskStatusAssignmentService taskStatusAssignmentService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private CacheManager cacheManager;
    @Mock private OrderMapper orderMapper;

    @InjectMocks
    private OrderService orderService;

    @Test
    void testCreateOrder() {
        UUID clinicId = UUID.randomUUID();

        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Тестовая клиника");
        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));

        ClinicUserCard patient = new ClinicUserCard();
        patient.setFullName("Иван Иванов");
        patient.setClinic(clinic);
        when(clinicUserCardRepository.findByFullNameAndRoleAndClinicId(eq("Иван Иванов"), eq("patient"), eq(clinicId)))
                .thenReturn(Optional.of(patient));

        ClinicUserCard doctor = new ClinicUserCard();
        doctor.setFullName("Петр Петров");
        when(clinicUserCardRepository.findByFullNameAndRoleAndClinicId(eq("Петр Петров"), eq("doctor"), eq(clinicId)))
                .thenReturn(Optional.of(doctor));

        OrderStatus status = new OrderStatus();
        status.setCode("INITIAL_FOR_TEST");
        status.setInitial(true);
        status.setName("Новая задача");

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderListResponseDto savedOrder = orderService.createOrder(createValidRequest(clinicId));

        assertThat(savedOrder).isNotNull();
        assertThat(savedOrder.orderNumber()).startsWith("ORD-");
    }

    private OrderCreateRequestDto createValidRequest(UUID clinicId) {
        return new OrderCreateRequestDto(
                clinicId,
                "Иван Иванов",
                "Петр Петров",
                LocalDate.now().plusDays(5),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Комментарий",
                List.of()
        );
    }
}
