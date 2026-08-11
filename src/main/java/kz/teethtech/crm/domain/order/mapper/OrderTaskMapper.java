package kz.teethtech.crm.domain.order.mapper;

import kz.teethtech.crm.domain.order.dto.OrderTaskUpdateRequestDto;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderTaskMapper {

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "workType", ignore = true)
    @Mapping(target = "color", ignore = true)
    @Mapping(target = "materials", ignore = true)
    @Mapping(target = "assignmentMode", ignore = true)
    @Mapping(target = "statusAssignees", ignore = true)
    void updateEntityFromDto(OrderTaskUpdateRequestDto dto, @MappingTarget OrderTask orderTask);
}
