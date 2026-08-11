package kz.teethtech.crm.domain.clinic.mapper;

import kz.teethtech.crm.domain.clinic.dto.ClinicDetailsResponseDto;
import kz.teethtech.crm.domain.clinic.dto.ClinicUpdateRequestDto;
import kz.teethtech.crm.domain.clinic.entity.Clinic;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ClinicMapper {

    ClinicDetailsResponseDto toDetailsDto(Clinic clinic);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(ClinicUpdateRequestDto dto, @MappingTarget Clinic clinic);
}