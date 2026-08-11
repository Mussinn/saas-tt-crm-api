package kz.teethtech.crm.domain.order.mapper;

import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.order.dto.ChangedByDto;
import kz.teethtech.crm.domain.order.dto.TaskHistoryEventDto;
import kz.teethtech.crm.domain.order.entity.OrderTaskHistory;
import kz.teethtech.crm.domain.order.enums.HistoryEventType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TaskHistoryMapper {

    @Mapping(target = "changedAt",  source = "history.createdAt")
    @Mapping(target = "eventType",  expression = "java(resolveEventType(history.getFieldName(), history.getNewValue()))")
    @Mapping(target = "changedBy",  source = "user")
    @Mapping(target = "id",         source = "history.id")
    TaskHistoryEventDto toDto(OrderTaskHistory history, User user);

    @Mapping(target = "userId",   source = "user.id")
    @Mapping(target = "fullName", source = "user.name")
    @Mapping(target = "initials", expression = "java(extractInitials(user.getName()))")
    ChangedByDto toChangedByDto(User user);

    default HistoryEventType resolveEventType(String fieldName, String newValue) {
        if (fieldName == null)                            return HistoryEventType.CREATED;
        if ("status_id".equals(fieldName)) {
            return HistoryEventType.STATUS_CHANGED;
        }
        if ("dental_technician_id".equals(fieldName))     return HistoryEventType.ASSIGNED;
        return HistoryEventType.FIELD_CHANGED;
    }

    default String extractInitials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
    }
}
