package kz.teethtech.crm.domain.clinic.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import kz.teethtech.crm.domain.clinic.dto.*;
import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.clinic.enums.ClinicUserCardRole;
import kz.teethtech.crm.domain.clinic.exception.ClinicBinAlreadyExistsException;
import kz.teethtech.crm.domain.clinic.exception.ClinicNotFoundException;
import kz.teethtech.crm.domain.clinic.mapper.ClinicMapper;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClinicService {

    @PersistenceContext
    private EntityManager entityManager;

    private final ClinicRepository clinicRepository;
    private final OrderRepository orderRepository;

    private final ClinicMapper clinicMapper;
    private final ClinicUserCardRepository clinicUserCardRepository;

    @Transactional
    public UUID createClinic(ClinicCreateRequestDto clinicCreateRequestDto) {

        if (clinicRepository.existsByBin(clinicCreateRequestDto.bin())) {
            throw new ClinicBinAlreadyExistsException("Clinic with BIN " + clinicCreateRequestDto.bin() + " already exists");
        }

        Clinic newClinic = new Clinic();
        newClinic.setName(clinicCreateRequestDto.name());
        newClinic.setBin(clinicCreateRequestDto.bin());
        newClinic.setPhone(clinicCreateRequestDto.phone());
        newClinic.setEmail(clinicCreateRequestDto.email());
        newClinic.setAddress(clinicCreateRequestDto.address());
        newClinic.setContactPerson(clinicCreateRequestDto.contactPerson());

        return clinicRepository.save(newClinic).getId();
    }

    @Transactional(readOnly = true)
    public Slice<ClinicListResponseDto> getAllClinic(Pageable pageable) {
        Slice<Clinic> clinicSlice = clinicRepository.findAllBy(pageable);

        List<UUID> clinicIds = clinicSlice.getContent().stream().map(Clinic::getId).toList();

        Map<UUID, ClinicOrdersCountView> statsMap = clinicRepository.countOrdersByClinicIds(clinicIds)
                .stream()
                .collect(Collectors.toMap(ClinicOrdersCountView::getClinicId, view -> view));

        return clinicSlice.map(clinic -> {
            ClinicOrdersCountView stats = statsMap.get(clinic.getId());
            long totalOrders = stats != null ? stats.getTotalOrders() : 0;
            long activeOrders = stats != null ? stats.getActiveOrders() : 0;
            long completedOrders = totalOrders - activeOrders;

            return new ClinicListResponseDto(
                    clinic.getId(), clinic.getName(), clinic.getAddress(), clinic.getPhone(),
                    totalOrders, activeOrders, completedOrders
            );
        });
    }

    @Transactional(readOnly = true)
    public ClinicDetailsResponseDto getClinicDetails(UUID id) {
        // 1. Получаем саму клинику
        Clinic clinic = clinicRepository.findById(id)
                .orElseThrow(() -> new ClinicNotFoundException(id));

        // 2. Считаем агрегированные финансы (быстро, на уровне БД)
        Object[] summary = orderRepository.getClinicFinancialSummary(id);
        Object[] row = (summary != null && summary.length > 0) ? (Object[]) summary[0] : new Object[]{0L, BigDecimal.ZERO, BigDecimal.ZERO};

        long totalOrdersCount = (Long) row[0];
        BigDecimal totalAmount = row[1] != null ? (BigDecimal) row[1] : BigDecimal.ZERO;
        BigDecimal totalPaid = row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO;
        BigDecimal totalDebt = totalAmount.subtract(totalPaid);

        // Возвращаем облегченный DTO без тяжелых массивов клиентов/докторов
        return new ClinicDetailsResponseDto(
                clinic.getId(), totalOrdersCount, totalAmount, totalPaid, totalDebt,
                clinic.getName(), clinic.getPhone(), clinic.getAddress(), clinic.getContactPerson(),
                clinic.getEmail(), "Общий прайс", clinic.getDiscountPercent(), clinic.getBin()
        );
    }

    @Transactional(readOnly = true)
    public Slice<ClinicUserDto> getClinicDoctors(UUID clinicId, Pageable pageable) {
        return clinicUserCardRepository.findByClinicIdAndRole(clinicId, ClinicUserCardRole.DOCTOR.getName(), pageable)
                .map(card -> new ClinicUserDto(card.getFullName()));
    }

    @Transactional(readOnly = true)
    public Slice<ClinicUserDto> getClinicPatients(UUID clinicId, Pageable pageable) {
        return clinicUserCardRepository.findByClinicIdAndRole(clinicId, ClinicUserCardRole.PATIENT.getName(), pageable)
                .map(card -> new ClinicUserDto(card.getFullName()));
    }

    @Transactional(readOnly = true)
    public Slice<ClinicOrderRowDto> getClinicOrders(UUID clinicId, Pageable pageable) {
        return orderRepository.findByPatientCardClinicId(clinicId, pageable)
                .map(order -> new ClinicOrderRowDto(
                        order.getOrderNumber(),
                        order.getPatientCard().getFullName(),
                        order.getComment(),
                        order.isActive(),
                        order.getTotalAmount(),
                        order.getPaidAmount()
                ));
    }

    @Transactional
    public void deleteById(UUID id) {
        Clinic clinic = clinicRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ClinicNotFoundException(id));
        clinicRepository.delete(clinic);
    }

    @Transactional
    public ClinicDetailsResponseDto updateClinic(UUID id, ClinicUpdateRequestDto dto) {
        Clinic clinic = clinicRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ClinicNotFoundException(id));

        clinicMapper.updateEntityFromDto(dto, clinic);

        return this.getClinicDetails(id);
    }

    @Transactional(readOnly = true)
    public Slice<ClinicSearchResponseDto> searchClinics(String name, Pageable pageable) {
        return clinicRepository.findByNameContainingIgnoreCase(name, pageable)
                .map(clinic -> new ClinicSearchResponseDto(
                        clinic.getId(),
                        clinic.getName(),
                        clinic.getAddress(),
                        clinic.getPhone()
                ));
    }
}
