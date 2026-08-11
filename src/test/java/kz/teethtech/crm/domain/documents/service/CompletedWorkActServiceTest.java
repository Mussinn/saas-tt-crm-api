package kz.teethtech.crm.domain.documents.service;

import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.documents.dto.CompletedWorkActDto;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompletedWorkActServiceTest {

    @Mock private OrderRepository orderRepository;

    @InjectMocks
    private CompletedWorkActService service;

    @Test
    void buildsCompletedWorkActFromClosedOrders() {
        ZonedDateTime start = ZonedDateTime.parse("2026-01-01T00:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2026-01-31T23:59:59Z");
        UUID clinicId = UUID.randomUUID();
        Order order = order(clinicId);

        when(orderRepository.findClosedForCompletedWorkAct(start.toOffsetDateTime(), end.toOffsetDateTime(), clinicId))
                .thenReturn(List.of(order));

        CompletedWorkActDto act = service.buildAct(start, end, clinicId);

        assertThat(act.documentNumber()).startsWith("ACT-20260101-20260131");
        assertThat(act.clinicCount()).isEqualTo(1);
        assertThat(act.orderCount()).isEqualTo(1);
        assertThat(act.taskCount()).isEqualTo(2);
        assertThat(act.totalAmount()).isEqualByComparingTo("230.00");
        assertThat(act.paidAmount()).isEqualByComparingTo("150.00");
        assertThat(act.debtAmount()).isEqualByComparingTo("80.00");
        assertThat(act.clinics().get(0).orders().get(0).lines()).hasSize(2);
    }

    @Test
    void listsCandidates() {
        ZonedDateTime start = ZonedDateTime.parse("2026-01-01T00:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2026-01-31T23:59:59Z");
        UUID clinicId = UUID.randomUUID();
        Order order = order(clinicId);

        when(orderRepository.findClosedForCompletedWorkAct(start.toOffsetDateTime(), end.toOffsetDateTime(), clinicId))
                .thenReturn(List.of(order));

        var candidates = service.findCandidates(start, end, clinicId);

        assertThat(candidates).hasSize(1);
        assertThat(candidates.get(0).orderId()).isEqualTo(order.getId());
        assertThat(candidates.get(0).clinicName()).isEqualTo("Demo Dental");
        assertThat(candidates.get(0).taskCount()).isEqualTo(2);
        assertThat(candidates.get(0).totalAmount()).isEqualByComparingTo("230.00");
        assertThat(candidates.get(0).paidAmount()).isEqualByComparingTo("150.00");
        assertThat(candidates.get(0).debtAmount()).isEqualByComparingTo("80.00");
        assertThat(candidates.get(0).actStatus()).isEqualTo("NOT_INCLUDED");
    }

    @Test
    void buildsPreviewFromSelectedClosedOrders() {
        UUID clinicId = UUID.randomUUID();
        Order order = order(clinicId);

        when(orderRepository.findClosedForCompletedWorkActPreview(List.of(order.getId())))
                .thenReturn(List.of(order));

        CompletedWorkActDto act = service.buildPreview(List.of(order.getId()));

        assertThat(act.orderCount()).isEqualTo(1);
        assertThat(act.totalAmount()).isEqualByComparingTo("230.00");
        assertThat(act.clinics().get(0).orders().get(0).orderId()).isEqualTo(order.getId());
    }

    private Order order(UUID clinicId) {
        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Demo Dental");
        clinic.setBin("123456789012");

        ClinicUserCard patient = new ClinicUserCard();
        patient.setFullName("Пациент");
        patient.setClinic(clinic);
        ClinicUserCard doctor = new ClinicUserCard();
        doctor.setFullName("Доктор");
        doctor.setClinic(clinic);

        WorkType crowns = new WorkType();
        crowns.setName("Коронка");
        WorkType model = new WorkType();
        model.setName("Модель");

        Order order = new Order();
        order.setId(UUID.randomUUID());
        order.setOrderNumber("ORD-1");
        order.setActive(false);
        order.setCompletedAt(OffsetDateTime.parse("2026-01-10T10:00:00Z"));
        order.setPatientCard(patient);
        order.setDoctorCard(doctor);
        order.setPaidAmount(new BigDecimal("150.00"));

        OrderTask task1 = new OrderTask();
        task1.setId(UUID.randomUUID());
        task1.setOrder(order);
        task1.setWorkType(crowns);
        task1.setQuantity(2);
        task1.setPricePerUnit(new BigDecimal("100.00"));
        task1.setDiscountPercent(new BigDecimal("10"));

        OrderTask task2 = new OrderTask();
        task2.setId(UUID.randomUUID());
        task2.setOrder(order);
        task2.setWorkType(model);
        task2.setQuantity(1);
        task2.setPricePerUnit(new BigDecimal("50.00"));
        task2.setDiscountPercent(BigDecimal.ZERO);

        order.getTasks().addAll(List.of(task1, task2));
        return order;
    }
}
