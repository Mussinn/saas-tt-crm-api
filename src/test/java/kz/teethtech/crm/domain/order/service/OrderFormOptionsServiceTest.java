package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.clinic.enums.ClinicUserCardRole;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderFormOptionsServiceTest {

    private final ClinicRepository clinics = mock(ClinicRepository.class);
    private final ClinicUserCardRepository clinicUsers = mock(ClinicUserCardRepository.class);
    private final MaterialRepository materials = mock(MaterialRepository.class);
    private final WorkTypeRepository workTypes = mock(WorkTypeRepository.class);
    private final ColorRepository colors = mock(ColorRepository.class);
    private final OrderFormOptionsService service =
            new OrderFormOptionsService(clinics, clinicUsers, materials, workTypes, colors);

    @Test
    void searchesPeopleWithinClinicAndNormalizesQuery() {
        UUID clinicId = UUID.randomUUID();
        ClinicUserCard card = new ClinicUserCard();
        card.setId(UUID.randomUUID());
        card.setFullName("Иванов Иван");
        when(clinics.existsById(clinicId)).thenReturn(true);
        when(clinicUsers.searchActive(eq(clinicId), eq("patient"), eq("иванов"), any(Pageable.class)))
                .thenReturn(new SliceImpl<>(List.of(card)));

        var result = service.searchPeople(clinicId, ClinicUserCardRole.PATIENT, "  ИВАНОВ ", 20);

        assertThat(result.getContent()).singleElement().satisfies(option -> {
            assertThat(option.id()).isEqualTo(card.getId());
            assertThat(option.label()).isEqualTo("Иванов Иван");
        });
    }

    @Test
    void materialSearchReturnsLightweightOptionAndCapsLimit() {
        Nomenclature nomenclature = new Nomenclature();
        nomenclature.setCode("MAT-ZR");
        Material material = new Material();
        material.setId(UUID.randomUUID());
        material.setName("Цирконий");
        material.setDescription("Диск");
        material.setNomenclature(nomenclature);
        when(materials.searchActive(eq("zr"), any(Pageable.class)))
                .thenReturn(new SliceImpl<>(List.of(material)));

        var result = service.searchMaterials(" ZR ", 500);

        assertThat(result.getContent()).singleElement().satisfies(option -> {
            assertThat(option.code()).isEqualTo("MAT-ZR");
            assertThat(option.label()).isEqualTo("Цирконий");
        });
        verify(materials).searchActive(eq("zr"), org.mockito.ArgumentMatchers.argThat(p -> p.getPageSize() == 50));
    }
}
