package kz.teethtech.crm.domain.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import kz.teethtech.crm.domain.clinic.enums.ClinicUserCardRole;
import kz.teethtech.crm.domain.order.dto.OrderFormOptionDto;
import kz.teethtech.crm.domain.order.service.OrderFormOptionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("orders/form-options")
@RequiredArgsConstructor
@Validated
@Tag(name = "6. Заказы", description = "Облегчённые справочники формы создания заказа")
@SecurityRequirement(name = "Bearer Authentication")
public class OrderFormOptionsController {

    private final OrderFormOptionsService service;

    @GetMapping("/people")
    @Operation(summary = "Поиск пациента или врача выбранной клиники для autocomplete")
    public ResponseEntity<Slice<OrderFormOptionDto>> people(
            @RequestParam UUID clinicId,
            @RequestParam ClinicUserCardRole role,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit) {
        return ResponseEntity.ok(service.searchPeople(clinicId, role, q, limit));
    }

    @GetMapping("/materials")
    @Operation(summary = "Поиск активных материалов для autocomplete")
    public ResponseEntity<Slice<OrderFormOptionDto>> materials(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit) {
        return ResponseEntity.ok(service.searchMaterials(q, limit));
    }

    @GetMapping("/work-types")
    @Operation(summary = "Поиск активных видов работ для autocomplete")
    public ResponseEntity<Slice<OrderFormOptionDto>> workTypes(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit) {
        return ResponseEntity.ok(service.searchWorkTypes(q, limit));
    }

    @GetMapping("/colors")
    @Operation(summary = "Поиск активных цветов для autocomplete")
    public ResponseEntity<Slice<OrderFormOptionDto>> colors(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit) {
        return ResponseEntity.ok(service.searchColors(q, limit));
    }
}
