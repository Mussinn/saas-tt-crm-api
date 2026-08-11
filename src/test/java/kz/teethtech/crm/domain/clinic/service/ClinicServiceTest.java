package kz.teethtech.crm.domain.clinic.service;

import kz.teethtech.crm.domain.clinic.dto.ClinicCreateRequestDto;
import kz.teethtech.crm.domain.clinic.dto.ClinicUpdateRequestDto;
import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.clinic.exception.ClinicBinAlreadyExistsException;
import kz.teethtech.crm.domain.clinic.exception.ClinicNotFoundException;
import kz.teethtech.crm.domain.clinic.mapper.ClinicMapper;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicServiceTest {

    @Mock private ClinicRepository clinicRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private ClinicMapper clinicMapper;
    @Mock private ClinicUserCardRepository clinicUserCardRepository;

    @InjectMocks
    private ClinicService clinicService;

    @Test
    void createClinicSuccess() {
        when(clinicRepository.existsByBin("123")).thenReturn(false);
        when(clinicRepository.save(any(Clinic.class))).thenAnswer(inv -> {
            Clinic c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        UUID id = clinicService.createClinic(new ClinicCreateRequestDto(
                "Clinic", "Contact", "+77001112233", "c@t.com", "addr", "123"));
        assertThat(id).isNotNull();
    }

    @Test
    void createClinicDuplicateBin() {
        when(clinicRepository.existsByBin("123")).thenReturn(true);
        assertThatThrownBy(() -> clinicService.createClinic(new ClinicCreateRequestDto(
                "Clinic", "Contact", "+77001112233", "c@t.com", "addr", "123")))
                .isInstanceOf(ClinicBinAlreadyExistsException.class);
    }

    @Test
    void getClinicDetailsCalculatesDebt() {
        UUID id = UUID.randomUUID();
        Clinic clinic = new Clinic();
        clinic.setId(id);
        clinic.setName("C");
        clinic.setPhone("1");
        clinic.setAddress("a");
        clinic.setContactPerson("p");
        when(clinicRepository.findById(id)).thenReturn(Optional.of(clinic));
        when(orderRepository.getClinicFinancialSummary(id))
                .thenReturn(new Object[]{new Object[]{5L, new BigDecimal("100"), new BigDecimal("40")}});

        var details = clinicService.getClinicDetails(id);
        assertThat(details.totalDebt()).isEqualByComparingTo("60");
        assertThat(details.totalOrdersCount()).isEqualTo(5L);
    }

    @Test
    void deleteAndUpdateNotFound() {
        UUID id = UUID.randomUUID();
        when(clinicRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> clinicService.deleteById(id))
                .isInstanceOf(ClinicNotFoundException.class);
    }

    @Test
    void deleteSoftDeletes() {
        UUID id = UUID.randomUUID();
        Clinic clinic = new Clinic();
        clinic.setId(id);
        when(clinicRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(clinic));
        clinicService.deleteById(id);
        verify(clinicRepository).delete(clinic);
    }

    @Test
    void updateClinic() {
        UUID id = UUID.randomUUID();
        Clinic clinic = new Clinic();
        clinic.setId(id);
        when(clinicRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(clinic));
        when(clinicRepository.findById(id)).thenReturn(Optional.of(clinic));
        when(orderRepository.getClinicFinancialSummary(id)).thenReturn(new Object[]{new Object[]{0L, BigDecimal.ZERO, BigDecimal.ZERO}});
        clinicService.updateClinic(id, new ClinicUpdateRequestDto("N", "a", "p", "e", "c", "b"));
        verify(clinicMapper).updateEntityFromDto(any(), eq(clinic));
    }

    private static <T> T eq(T value) {
        return org.mockito.ArgumentMatchers.eq(value);
    }
}
