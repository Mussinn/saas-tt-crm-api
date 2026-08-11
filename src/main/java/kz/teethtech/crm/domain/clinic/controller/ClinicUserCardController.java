package kz.teethtech.crm.domain.clinic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.clinic.dto.ClinicUserDto;
import kz.teethtech.crm.domain.clinic.service.ClinicUserCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("patientCard")
@RequiredArgsConstructor
@Tag(name = "4. Карточки Пациентов", description = "Управление конфиденциальными медицинскими картами пациентов")
@SecurityRequirement(name = "Bearer Authentication")
public class ClinicUserCardController {

    private final ClinicUserCardService clinicUserCardService;

    // В будущем: создавать карточки пациентов могут ADMIN или DISPATCHER при ручном вводе заказа
    // @PostMapping
    // @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    // @Operation(summary = "Создать карточку пациента", description = "🛑 **Доступ: ADMIN, DISPATCHER**")
    // public ResponseEntity<UUID> createPatientCard(@Valid @RequestBody PatientCreateRequestDto patientCreateRequestDto) { ... }

    @DeleteMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Удалить карточку пациента",
            description = "🛑 **Доступ: только ADMIN** \n\nДеструктивное действие. Полное удаление персональных и медицинских данных пациента из системы."
    )
    public ResponseEntity<Void> deleteById(@PathVariable UUID id) {
        clinicUserCardService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // В будущем: изменять данные пациента (опечатка в имени, не тот год рождения) — ADMIN или DISPATCHER
    // @PatchMapping("{id}")
    // @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    // @Operation(summary = "Обновить данные в карточке пациента", description = "🛑 **Доступ: ADMIN, DISPATCHER**")
    // public ResponseEntity<Void> update(@Valid @RequestBody ClinicUserDto clinicUserDto) { ... }
}