package kz.teethtech.crm.domain.identity.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.identity.dto.*;
import kz.teethtech.crm.domain.identity.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("users")
@RequiredArgsConstructor
@Tag(name = "1. Пользователи и Персонал", description = "Управление учетными записями сотрудников CRM")
@SecurityRequirement(name = "Bearer Authentication")
public class UserController {

    private final UserService userService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Создать сотрудника", description = "🛑 **Доступ: ADMIN, DISPATCHER** \n\nРегистрация нового сотрудника в системе.")
    public ResponseEntity<UUID> createEmployee(@Valid @RequestBody EmployeeCreateRequestDto requestDto) {
        UUID employeeId = userService.createUser(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeId);
    }

    @PostMapping("batch")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Массовое создание сотрудников", description = "🛑 **Доступ: только ADMIN** \n\nПакетная загрузка пользователей.")
    public ResponseEntity<List<UUID>> createEmployeesBatch(@Valid @RequestBody EmployeeBatchCreateRequestDto batchRequestDto) {
        List<UUID> createdIds = userService.createEmployeesBatch(batchRequestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdIds);
    }

    @PatchMapping("{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    @Operation(summary = "Обновить профиль сотрудника", description = "🟢 **Доступ: ADMIN или Владелец профиля** \n\nПозволяет редактировать свои данные или данные любого сотрудника админом.")
    public ResponseEntity<Void> updateUser(@PathVariable UUID id, @Valid @RequestBody EmployeeUpdateRequestDto requestDto) {
        userService.updateUser(id, requestDto);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("{id}/change-password")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    @Operation(summary = "Смена пароля", description = "🟢 **Доступ: ADMIN или Владелец профиля** \n\nБезопасная смена пароля.")
    public ResponseEntity<Void> changePassword(@PathVariable UUID id, @Valid @RequestBody ChangePasswordRequestDto requestDto) {
        userService.changePassword(id, requestDto.newPassword());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("{id}/admin-setup")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Админская настройка прав", description = "🛑 **Доступ: только ADMIN** \n\nИзменение ролей, доступов и системных параметров пользователя.")
    public ResponseEntity<Void> adminUpdateUser(@PathVariable UUID id, @Valid @RequestBody EmployeeAdminUpdateRequestDto requestDto) {
        userService.adminUpdateUser(id, requestDto);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Получить список всех сотрудников", description = "🟡 **Доступ: Любой авторизованный пользователь** \n\nИспользуется для назначения мастеров на задачи.")
    public ResponseEntity<List<EmployeeListResponseDto>> getAllEmployee() {
        return ResponseEntity.status(HttpStatus.OK).body(userService.getAllEmployee());
    }

    @DeleteMapping("{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Удалить сотрудника", description = "🛑 **Доступ: только ADMIN** \n\nПолное удаление (или soft-delete) пользователя из CRM.")
    public ResponseEntity<Void> deleteById(@PathVariable UUID id) {
        userService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}