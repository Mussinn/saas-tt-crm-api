package kz.teethtech.crm.domain.warehouse.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.warehouse.dto.ConsumptionNormRequestDto; // Создать под ваш проект
import kz.teethtech.crm.domain.warehouse.entity.NomenclatureConsumptionNorm;
import kz.teethtech.crm.domain.warehouse.repository.NomenclatureConsumptionNormRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("nomenclature-norms")
@RequiredArgsConstructor
@Tag(name = "8. Склад и Инвентаризация", description = "Управление нормами расхода материалов под типы зуботехнических работ")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasAnyRole('ADMIN', 'STOREKEEPER')")
public class NomenclatureConsumptionNormController {

    private final NomenclatureConsumptionNormRepository normRepository;

    @PostMapping
    @Operation(
            summary = "Создать или обновить норму расхода",
            description = "Upsert по тройке workTypeId + materialId + nomenclatureId. Для одной пары работа + " +
                    "материал можно сохранить несколько складских компонентов рецепта. Норма определяет, сколько единиц выбранной " +
                    "номенклатуры будет автоматически зарезервировано и списано для задачи данного вида работы. " +
                    "wastePercent добавляет норматив технологических потерь."
    )
    public ResponseEntity<NomenclatureConsumptionNorm> saveNorm(@Valid @RequestBody ConsumptionNormRequestDto dto) {

        // Один рецепт содержит несколько строк: отдельную для каждой складской позиции.
        NomenclatureConsumptionNorm norm = normRepository
                .findByWorkTypeIdAndMaterialIdAndNomenclatureId(
                        dto.workTypeId(), dto.materialId(), dto.nomenclatureId())
                .orElseGet(NomenclatureConsumptionNorm::new);

        norm.setWorkTypeId(dto.workTypeId());
        norm.setMaterialId(dto.materialId());
        norm.setNomenclatureId(dto.nomenclatureId());
        norm.setNormQuantity(dto.normQuantity());
        norm.setWastePercent(dto.wastePercent() != null ? dto.wastePercent() : java.math.BigDecimal.ZERO);

        return ResponseEntity.status(HttpStatus.CREATED).body(normRepository.save(norm));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Удалить норму расхода",
            description = "Удаляет правило автоматического расчёта материала. Уже созданные складские движения не изменяются."
    )
    public ResponseEntity<Void> deleteNorm(@PathVariable UUID id) {
        normRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
