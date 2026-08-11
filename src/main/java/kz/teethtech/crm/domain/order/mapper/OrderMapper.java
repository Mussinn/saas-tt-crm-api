package kz.teethtech.crm.domain.order.mapper;

import kz.teethtech.crm.domain.clinic.dto.ClinicUpdateRequestDto;
import kz.teethtech.crm.domain.clinic.entity.Clinic;
import kz.teethtech.crm.domain.order.dto.ClinicShortDto;
import kz.teethtech.crm.domain.order.dto.OrderDetailsResponseDto;
import kz.teethtech.crm.domain.order.dto.OrderUpdateRequestDto;
import kz.teethtech.crm.domain.order.entity.Order;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderMapper {

    @Mapping(target = "patientFullName", source = "patientCard.fullName")
    @Mapping(target = "doctorFullName", source = "doctorCard.fullName")
    @Mapping(target = "clinic", source = "patientCard.clinic")
    OrderDetailsResponseDto toDetailsDto(Order order);

    ClinicShortDto clinicToClinicShortDto(Clinic clinic);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(OrderUpdateRequestDto dto, @MappingTarget Order order);

}