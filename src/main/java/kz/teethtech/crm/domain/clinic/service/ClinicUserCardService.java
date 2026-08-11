package kz.teethtech.crm.domain.clinic.service;

import kz.teethtech.crm.domain.clinic.dto.ClinicUserCreateRequestDto;
import kz.teethtech.crm.domain.clinic.dto.ClinicUserDto;
import kz.teethtech.crm.domain.clinic.entity.ClinicUserCard;
import kz.teethtech.crm.domain.clinic.exception.ClinicNotFoundException;
import kz.teethtech.crm.domain.clinic.exception.PatientCardNotFoundException;
import kz.teethtech.crm.domain.clinic.repository.ClinicRepository;
import kz.teethtech.crm.domain.clinic.repository.ClinicUserCardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

//Todo Уточнить и реализовать
@Service
@RequiredArgsConstructor
public class ClinicUserCardService {
    private final ClinicUserCardRepository clinicUserCardRepository;
    private final ClinicRepository clinicRepository;

    public UUID createPatientCard(ClinicUserCreateRequestDto clinicUserCreateRequestDto) {
        if (clinicRepository.existsById(clinicUserCreateRequestDto.clinic_id())) {
            throw new ClinicNotFoundException(clinicUserCreateRequestDto.clinic_id());
        }

        ClinicUserCard newClinicUserCard = new ClinicUserCard();

        newClinicUserCard.setFullName(clinicUserCreateRequestDto.patient_full_name());
        newClinicUserCard.setClinic(clinicRepository.findById(clinicUserCreateRequestDto.clinic_id()).orElseThrow(() -> new ClinicNotFoundException(clinicUserCreateRequestDto.clinic_id())));

        return clinicUserCardRepository.save(newClinicUserCard).getId();
    }

    @Transactional
    public void deleteById(UUID id) {
        ClinicUserCard clinicUserCard = clinicUserCardRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new PatientCardNotFoundException(id));
        clinicUserCardRepository.delete(clinicUserCard);
    }

    @Transactional
    public void update(UUID id, ClinicUserDto clinicUserDto) {
        ClinicUserCard clinicUserCard = clinicUserCardRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new PatientCardNotFoundException(id));
        clinicUserCard.setFullName(clinicUserDto.fullName());
        clinicUserCardRepository.save(clinicUserCard);
    }
}
