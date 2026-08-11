package kz.teethtech.crm.domain.order.service;

import jakarta.persistence.EntityNotFoundException;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.order.dto.TaskHistoryEventDto;
import kz.teethtech.crm.domain.order.dto.TaskHistorySliceDto;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.order.entity.OrderTaskHistory;
import kz.teethtech.crm.domain.order.mapper.TaskHistoryMapper;
import kz.teethtech.crm.domain.order.repository.OrderTaskHistoryRepository;
import kz.teethtech.crm.domain.order.repository.OrderTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderTaskHistoryService {

    private final OrderTaskHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final OrderTaskRepository taskRepository;
    private final TaskHistoryMapper mapper;

    @Transactional
    public void saveHistory(OrderTask task, String fieldName, String oldValue, String newValue, UUID changedBy, String comment) {
        OrderTaskHistory history = new OrderTaskHistory();
        log.info("сервисная часть. Записываем историю для задачи: {}", task.getId());

        history.setTask(task);
        history.setFieldName(fieldName);
        history.setOldValue(oldValue);
        history.setNewValue(newValue);
        history.setChangedBy(changedBy);
        history.setComment(comment);
        historyRepository.save(history);
    }

    public TaskHistorySliceDto getHistoryPage(UUID taskId, Pageable pageable) {
        if (!taskRepository.existsById(taskId)) {
            throw new EntityNotFoundException("Task not found: " + taskId);
        }

        Slice<OrderTaskHistory> slice = historyRepository
                .findAllByTaskIdOrderByCreatedAtDesc(taskId, pageable);

        // Один запрос на всех пользователей вместо N
        Set<UUID> userIds = slice.getContent().stream()
                .map(OrderTaskHistory::getChangedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, User> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<TaskHistoryEventDto> content = slice.getContent().stream()
                .map(h -> mapper.toDto(h, userMap.get(h.getChangedBy())))
                .toList();

        return new TaskHistorySliceDto(
                content,
                slice.getNumber(),
                slice.getSize(),
                slice.hasNext()
        );
    }
}
