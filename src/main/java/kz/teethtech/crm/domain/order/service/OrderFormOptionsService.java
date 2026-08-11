package kz.teethtech.crm.domain.order.service;

import kz.teethtech.crm.domain.clinic.enums.ClinicUserCardRole;
import kz.teethtech.crm.domain.clinic.exception.ClinicNotFoundException;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import kz.teethtech.crm.domain.order.dto.OrderFormOptionDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderFormOptionsService {

    private final ClinicRepository clinics;
    private final ClinicUserCardRepository clinicUsers;
    private final MaterialRepository materials;
    private final WorkTypeRepository workTypes;
    private final ColorRepository colors;

    @Transactional(readOnly = true)
    public Slice<OrderFormOptionDto> searchPeople(UUID clinicId, ClinicUserCardRole role,
                                                  String query, int limit) {
        if (!clinics.existsById(clinicId)) {
            throw new ClinicNotFoundException(clinicId);
        }
        return clinicUsers.searchActive(clinicId, role.getName(), normalizeQuery(query), page(limit))
                .map(card -> new OrderFormOptionDto(card.getId(), card.getFullName(), role.getName(), null));
    }

    @Transactional(readOnly = true)
    public Slice<OrderFormOptionDto> searchMaterials(String query, int limit) {
        return materials.searchActive(normalizeQuery(query), page(limit))
                .map(material -> new OrderFormOptionDto(
                        material.getId(),
                        material.getName(),
                        material.getNomenclature() != null ? material.getNomenclature().getCode() : null,
                        material.getDescription()));
    }

    @Transactional(readOnly = true)
    public Slice<OrderFormOptionDto> searchWorkTypes(String query, int limit) {
        return workTypes.searchActive(normalizeQuery(query), page(limit))
                .map(workType -> new OrderFormOptionDto(
                        workType.getId(), workType.getName(), workType.getCode(), workType.getDescription()));
    }

    @Transactional(readOnly = true)
    public Slice<OrderFormOptionDto> searchColors(String query, int limit) {
        return colors.searchActive(normalizeQuery(query), page(limit))
                .map(color -> new OrderFormOptionDto(
                        color.getId(), color.getCode(), color.getCode(), color.getName()));
    }

    private PageRequest page(int limit) {
        return PageRequest.of(0, Math.min(Math.max(limit, 1), 50));
    }

    private String normalizeQuery(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }
}
