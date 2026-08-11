package kz.teethtech.crm.domain.documents.service;

import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.documents.dto.CompletedWorkActCandidateDto;
import kz.teethtech.crm.domain.documents.dto.CompletedWorkActDto;
import kz.teethtech.crm.domain.documents.exception.DocumentException;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CompletedWorkActService {

    private static final DateTimeFormatter DOCUMENT_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public CompletedWorkActDto buildAct(ZonedDateTime startDate, ZonedDateTime endDate, UUID clinicId) {
        if (startDate.isAfter(endDate)) {
            throw new DocumentException("Дата начала акта не может быть позже даты окончания");
        }

        OffsetDateTime start = startDate.toOffsetDateTime();
        OffsetDateTime end = endDate.toOffsetDateTime();
        List<Order> orders = orderRepository.findClosedForCompletedWorkAct(start, end, clinicId);
        return buildActFromOrders(startDate, endDate, clinicId, orders);
    }

    @Transactional(readOnly = true)
    public List<CompletedWorkActCandidateDto> findCandidates(ZonedDateTime startDate, ZonedDateTime endDate, UUID clinicId) {
        if (startDate.isAfter(endDate)) {
            throw new DocumentException("Дата начала списка не может быть позже даты окончания");
        }

        return orderRepository.findClosedForCompletedWorkAct(
                        startDate.toOffsetDateTime(),
                        endDate.toOffsetDateTime(),
                        clinicId
                ).stream()
                .map(this::toCandidate)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompletedWorkActDto buildPreview(List<UUID> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            throw new DocumentException("Выберите хотя бы один закрытый ордер");
        }

        List<UUID> uniqueOrderIds = orderIds.stream().distinct().toList();
        List<Order> orders = orderRepository.findClosedForCompletedWorkActPreview(uniqueOrderIds);
        Set<UUID> foundIds = orders.stream()
                .map(Order::getId)
                .collect(Collectors.toCollection(HashSet::new));
        List<UUID> missingIds = uniqueOrderIds.stream()
                .filter(id -> !foundIds.contains(id))
                .toList();
        if (!missingIds.isEmpty()) {
            throw new DocumentException("Некоторые ордера не найдены или ещё не закрыты: " + missingIds);
        }

        ZonedDateTime startDate = orders.stream()
                .map(Order::getCompletedAt)
                .min(OffsetDateTime::compareTo)
                .orElse(OffsetDateTime.now(ZoneOffset.UTC))
                .toZonedDateTime();
        ZonedDateTime endDate = orders.stream()
                .map(Order::getCompletedAt)
                .max(OffsetDateTime::compareTo)
                .orElse(OffsetDateTime.now(ZoneOffset.UTC))
                .toZonedDateTime();

        return buildActFromOrders(startDate, endDate, null, orders);
    }

    private CompletedWorkActDto buildActFromOrders(
            ZonedDateTime startDate,
            ZonedDateTime endDate,
            UUID clinicId,
            List<Order> orders
    ) {
        List<CompletedWorkActDto.CompletedWorkActClinicDto> clinics = orders.stream()
                .collect(Collectors.groupingBy(
                        order -> order.getPatientCard().getClinic().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ))
                .values().stream()
                .map(this::toClinicAct)
                .sorted(Comparator.comparing(CompletedWorkActDto.CompletedWorkActClinicDto::clinicName,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();

        int taskCount = clinics.stream()
                .mapToInt(CompletedWorkActDto.CompletedWorkActClinicDto::taskCount)
                .sum();
        BigDecimal totalAmount = sum(clinics, CompletedWorkActDto.CompletedWorkActClinicDto::totalAmount);
        BigDecimal paidAmount = sum(clinics, CompletedWorkActDto.CompletedWorkActClinicDto::paidAmount);
        BigDecimal debtAmount = sum(clinics, CompletedWorkActDto.CompletedWorkActClinicDto::debtAmount);

        return new CompletedWorkActDto(
                documentNumber(startDate, endDate, clinicId),
                "Акт выполненных работ",
                ZonedDateTime.now(ZoneOffset.UTC),
                startDate,
                endDate,
                clinics.size(),
                orders.size(),
                taskCount,
                totalAmount,
                paidAmount,
                debtAmount,
                clinics
        );
    }

    private CompletedWorkActCandidateDto toCandidate(Order order) {
        Clinic clinic = order.getPatientCard().getClinic();
        BigDecimal totalAmount = calculateOrderTotal(order);
        BigDecimal paidAmount = amount(order.getPaidAmount());
        return new CompletedWorkActCandidateDto(
                order.getId(),
                order.getOrderNumber(),
                clinic.getId(),
                clinic.getName(),
                order.getPatientCard() != null ? order.getPatientCard().getFullName() : null,
                order.getDoctorCard() != null ? order.getDoctorCard().getFullName() : null,
                order.getCompletedAt(),
                (int) order.getTasks().stream().filter(task -> task.getDeletedAt() == null).count(),
                totalAmount,
                paidAmount,
                totalAmount.subtract(paidAmount).max(BigDecimal.ZERO),
                "NOT_INCLUDED"
        );
    }

    private CompletedWorkActDto.CompletedWorkActClinicDto toClinicAct(List<Order> orders) {
        Clinic clinic = orders.get(0).getPatientCard().getClinic();
        List<CompletedWorkActDto.CompletedWorkActOrderDto> orderLines = orders.stream()
                .sorted(Comparator.comparing(Order::getCompletedAt, Comparator.nullsLast(OffsetDateTime::compareTo))
                        .thenComparing(Order::getOrderNumber, Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(this::toOrderAct)
                .toList();

        int taskCount = orderLines.stream()
                .mapToInt(order -> order.lines().size())
                .sum();

        return new CompletedWorkActDto.CompletedWorkActClinicDto(
                clinic.getId(),
                clinic.getName(),
                clinic.getBin(),
                clinic.getAddress(),
                clinic.getPhone(),
                orderLines.size(),
                taskCount,
                sum(orderLines, CompletedWorkActDto.CompletedWorkActOrderDto::totalAmount),
                sum(orderLines, CompletedWorkActDto.CompletedWorkActOrderDto::paidAmount),
                sum(orderLines, CompletedWorkActDto.CompletedWorkActOrderDto::debtAmount),
                orderLines
        );
    }

    private CompletedWorkActDto.CompletedWorkActOrderDto toOrderAct(Order order) {
        List<CompletedWorkActDto.CompletedWorkActLineDto> lines = order.getTasks().stream()
                .filter(task -> task.getDeletedAt() == null)
                .sorted(Comparator.comparing(task -> task.getWorkType() != null ? task.getWorkType().getName() : ""))
                .map(this::toLine)
                .toList();
        if (lines.isEmpty()) {
            throw new DocumentException("В закрытом ордере " + order.getOrderNumber() + " нет активных задач для акта");
        }

        BigDecimal totalAmount = sum(lines, CompletedWorkActDto.CompletedWorkActLineDto::totalAmount);
        BigDecimal paidAmount = amount(order.getPaidAmount());
        BigDecimal debtAmount = totalAmount.subtract(paidAmount).max(BigDecimal.ZERO);

        return new CompletedWorkActDto.CompletedWorkActOrderDto(
                order.getId(),
                order.getOrderNumber(),
                order.getCompletedAt(),
                order.getPatientCard() != null ? order.getPatientCard().getFullName() : null,
                order.getDoctorCard() != null ? order.getDoctorCard().getFullName() : null,
                totalAmount,
                paidAmount,
                debtAmount,
                lines
        );
    }

    private BigDecimal calculateOrderTotal(Order order) {
        return order.getTasks().stream()
                .filter(task -> task.getDeletedAt() == null)
                .map(this::calculateLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private CompletedWorkActDto.CompletedWorkActLineDto toLine(OrderTask task) {
        BigDecimal totalAmount = calculateLineTotal(task);
        int quantity = task.getQuantity() != null ? task.getQuantity() : 0;
        BigDecimal pricePerUnit = amount(task.getPricePerUnit());
        BigDecimal grossAmount = pricePerUnit.multiply(BigDecimal.valueOf(quantity));
        BigDecimal discountPercent = amount(task.getDiscountPercent());
        BigDecimal discountAmount = grossAmount.multiply(discountPercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        return new CompletedWorkActDto.CompletedWorkActLineDto(
                task.getId(),
                task.getWorkType() != null ? task.getWorkType().getName() : null,
                quantity,
                pricePerUnit,
                discountPercent,
                discountAmount,
                totalAmount
        );
    }

    private BigDecimal calculateLineTotal(OrderTask task) {
        int quantity = task.getQuantity() != null ? task.getQuantity() : 0;
        BigDecimal grossAmount = amount(task.getPricePerUnit()).multiply(BigDecimal.valueOf(quantity));
        BigDecimal discountAmount = grossAmount.multiply(amount(task.getDiscountPercent()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return grossAmount.subtract(discountAmount);
    }

    private String documentNumber(ZonedDateTime startDate, ZonedDateTime endDate, UUID clinicId) {
        String clinicPart = clinicId != null ? "-" + clinicId.toString().substring(0, 8).toUpperCase() : "";
        return "ACT-" + startDate.format(DOCUMENT_DATE_FORMAT) + "-" + endDate.format(DOCUMENT_DATE_FORMAT) + clinicPart;
    }

    private BigDecimal amount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private <T> BigDecimal sum(List<T> items, Function<T, BigDecimal> extractor) {
        return items.stream()
                .map(extractor)
                .map(this::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
