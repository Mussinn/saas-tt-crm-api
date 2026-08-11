package kz.teethtech.crm.domain.workflow.service;

import kz.teethtech.crm.domain.workflow.dto.OrderStatusDto;
import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusAlreadyExistsException;
import kz.teethtech.crm.domain.workflow.exception.OrderStatusNotFoundException;
import kz.teethtech.crm.domain.workflow.repository.OrderStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderStatusService {

    private final OrderStatusRepository orderStatusRepository;

    @Transactional(readOnly = true)
    public List<OrderStatusDto> getAllSorted() {
        return orderStatusRepository.findAllByOrderBySortOrderAsc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public OrderStatusDto create(OrderStatusDto dto) {
        if (orderStatusRepository.existsByName(dto.name()) || orderStatusRepository.existsByCode(normalizeCode(dto.code()))) {
            throw new OrderStatusAlreadyExistsException("Статус с таким названием уже существует");
        }
        OrderStatus status = new OrderStatus();
        status.setCode(normalizeCode(dto.code()));
        status.setName(dto.name());
        status.setDescription(dto.description());
        status.setSortOrder(dto.sortOrder() != null ? dto.sortOrder() : 0);
        status.setColorHex(dto.colorHex());
        status.setInitial(dto.initial());
        status.setTerminal(dto.terminal());
        status.setReview(dto.review());

        OrderStatus saved = orderStatusRepository.save(status);
        return toDto(saved);
    }

    @Transactional
    public OrderStatusDto update(UUID id, OrderStatusDto dto) {
        OrderStatus status = orderStatusRepository.findById(id)
                .orElseThrow(() -> new OrderStatusNotFoundException(id));

        status.setName(dto.name());
        status.setDescription(dto.description());
        status.setSortOrder(dto.sortOrder());
        status.setColorHex(dto.colorHex());
        status.setInitial(dto.initial());
        status.setTerminal(dto.terminal());
        status.setReview(dto.review());

        return toDto(status);
    }

    @Transactional
    public void deleteById(UUID id) {
        OrderStatus orderStatus = orderStatusRepository.findById(id)
                .orElseThrow(() -> new OrderStatusNotFoundException(id));
        orderStatusRepository.deleteById(id);
    }

    private OrderStatusDto toDto(OrderStatus status) {
        return new OrderStatusDto(status.getId(), status.getCode(), status.getName(), status.getDescription(),
                status.getSortOrder(), status.getColorHex(), status.isInitial(), status.isTerminal(), status.isReview());
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }

}
