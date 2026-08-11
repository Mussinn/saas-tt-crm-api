package kz.teethtech.crm.domain.dictionary.service;

import kz.teethtech.crm.domain.dictionary.dto.MaterialCreateRequestDto;
import kz.teethtech.crm.domain.dictionary.dto.MaterialDto;
import kz.teethtech.crm.domain.dictionary.dto.MaterialUpdateRequestDto;
import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityAlreadyExistsException;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.MaterialRepository;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import kz.teethtech.crm.domain.warehouse.service.NomenclatureService;
import kz.teethtech.crm.domain.warehouse.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MaterialService {

    private final MaterialRepository materialRepository;
    private final NomenclatureService nomenclatureService;
    private final StockService stockService;

    @Transactional(readOnly = true)
    public List<MaterialDto> getAll(Boolean activeOnly) {
        List<Material> materials = (activeOnly != null && activeOnly)
                ? materialRepository.findAllByIsActiveTrue()
                : materialRepository.findAll();

        return materials.stream().map(this::toDto).toList();
    }

    @Transactional
    public MaterialDto create(MaterialCreateRequestDto dto) {
        if (materialRepository.existsByName(dto.name())) {
            throw new DictionaryEntityAlreadyExistsException("Материал", dto.name());
        }

        Nomenclature nomenclature = nomenclatureService.createWithZeroBalance(
                dto.nomenclatureCode(), dto.name(), dto.unit(), null);

        Material material = new Material();
        material.setName(dto.name());
        material.setDescription(dto.description());
        material.setActive(true);
        material.setNomenclature(nomenclature);

        Material saved = materialRepository.save(material);
        return toDto(saved);
    }

    @Transactional
    public MaterialDto update(UUID id, MaterialUpdateRequestDto dto) {
        Material material = materialRepository.findById(id)
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Материал", id));

        if (dto.name() != null) {
            material.setName(dto.name());
        }
        if (dto.description() != null) {
            material.setDescription(dto.description());
        }
        if (dto.isActive() != null) {
            material.setActive(dto.isActive());
            if (!dto.isActive()) {
                nomenclatureService.deactivate(material.getNomenclature().getId());
            }
        }

        if (dto.name() != null || dto.unit() != null) {
            String newName = dto.name() != null ? dto.name() : material.getName();
            String newUnit = dto.unit() != null ? dto.unit() : material.getNomenclature().getUnit();
            nomenclatureService.updateNameAndUnit(material.getNomenclature().getId(), newName, newUnit);
        }

        return toDto(material);
    }

    @Transactional
    public void deleteById(UUID id) {
        Material material = materialRepository.findById(id)
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Материал", id));

        material.setActive(false);
        materialRepository.delete(material);

        nomenclatureService.deactivate(material.getNomenclature().getId());
    }

    private MaterialDto toDto(Material m) {
        Nomenclature n = m.getNomenclature();

        return new MaterialDto(
                m.getId(),
                m.getName(),
                m.getDescription(),
                m.isActive(),
                n.getId(),
                n.getCode(),
                n.getUnit(),
                stockService.getCurrentBalance(n.getId())
        );
    }

    public MaterialDto getById(UUID id) {
        return toDto(materialRepository.findById(id).orElseThrow(() -> new DictionaryEntityNotFoundException("Материал", id)));
    }
}
