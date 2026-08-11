package kz.teethtech.crm.domain.clinic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.clinic.dto.*;
import kz.teethtech.crm.domain.clinic.service.ClinicService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springdoc.core.annotations.ParameterObject;

import java.util.UUID;

@RestController
@RequestMapping("clinics")
@RequiredArgsConstructor
@Tag(name = "2. Стоматологические Клиники", description = "Управление клиниками-контрагентами")
@SecurityRequirement(name = "Bearer Authentication")
public class ClinicController {

    private final ClinicService clinicService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Создать клинику", description = "Создаёт контрагента и возвращает UUID новой клиники. **Доступ: ADMIN, DISPATCHER**")
    public ResponseEntity<UUID> createClinic(@Valid @RequestBody ClinicCreateRequestDto clinicCreateRequestDto) {
        UUID clinicId = clinicService.createClinic(clinicCreateRequestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicId);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Получить список клиник (Slice)", description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\nПагинированный список для административной панели.")
    public ResponseEntity<Slice<ClinicListResponseDto>> getAllClinic(
            @ParameterObject @PageableDefault(size = 10, page = 0, sort = "name") Pageable pageable
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(clinicService.getAllClinic(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Детали клиники по ID", description = "🟡 **Доступ: Любой авторизованный пользователь** \n\nТехники могут смотреть адреса/контакты клиники.")
    public ResponseEntity<ClinicDetailsResponseDto> getDetails(@PathVariable UUID id) {
        return ResponseEntity.ok(clinicService.getClinicDetails(id));
    }

    @GetMapping("/{id}/doctors")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Список врачей клиники", description = "Пагинированный список врачей, связанных с клиникой. Используется при создании и фильтрации заказов. **Доступ: ADMIN, DISPATCHER**")
    public ResponseEntity<Slice<ClinicUserDto>> getDoctors(
            @PathVariable UUID id,
            @ParameterObject @PageableDefault(size = 10, sort = "fullName") Pageable pageable) {
        return ResponseEntity.ok(clinicService.getClinicDoctors(id, pageable));
    }

    @GetMapping("/{id}/patients")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Список пациентов клиники", description = "Пагинированный список карточек пациентов клиники. Содержит персональные данные. **Доступ: ADMIN, DISPATCHER**")
    public ResponseEntity<Slice<ClinicUserDto>> getPatients(
            @PathVariable UUID id,
            @ParameterObject @PageableDefault(size = 10, sort = "fullName") Pageable pageable) {
        return ResponseEntity.ok(clinicService.getClinicPatients(id, pageable));
    }

    @GetMapping("/{id}/orders")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "История заказов клиники", description = "Возвращает заказы клиники от новых к старым, включая суммы и текущее состояние. **Доступ: ADMIN, DISPATCHER**")
    public ResponseEntity<Slice<ClinicOrderRowDto>> getOrders(
            @PathVariable UUID id,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(clinicService.getClinicOrders(id, pageable));
    }

    @DeleteMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Удалить клинику", description = "Удаляет клинику согласно правилам сервиса; при наличии запрещающих связей возвращается конфликт. **Доступ: ADMIN**")
    public ResponseEntity<Void> deleteById(@PathVariable UUID id) {
        clinicService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Редактировать данные клиники", description = "Частично обновляет реквизиты и возвращает актуальную полную карточку клиники. **Доступ: ADMIN, DISPATCHER**")
    public ResponseEntity<ClinicDetailsResponseDto> updateClinic(@PathVariable UUID id, @Valid @RequestBody ClinicUpdateRequestDto dto) {
        return ResponseEntity.status(HttpStatus.OK).body(clinicService.updateClinic(id, dto));
    }

    @GetMapping("/search")
    @Operation(summary = "Быстрый поиск клиник по названию", description = "🟡 **Доступ: Любой авторизованный пользователь** \n\nНужен техникам/операторам при привязке нарядов.")
    public ResponseEntity<Slice<ClinicSearchResponseDto>> search(
            @RequestParam(required = false, defaultValue = "") String name,
            @ParameterObject @PageableDefault(size = 10, page = 0) Pageable pageable
    ) {
        Slice<ClinicSearchResponseDto> result = clinicService.searchClinics(name, pageable);
        return ResponseEntity.ok(result);
    }
}
