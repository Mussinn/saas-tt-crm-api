package kz.teethtech.crm.domain.dictionary.service;

import kz.teethtech.crm.domain.dictionary.dto.WorkTypeDto;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityAlreadyExistsException;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkTypeService {

    private final WorkTypeRepository workTypeRepository;

    @Transactional(readOnly = true)
    public List<WorkTypeDto> getAll(Boolean activeOnly) {
        List<WorkType> types = (activeOnly != null && activeOnly)
                ? workTypeRepository.findAllByIsActiveTrue()
                : workTypeRepository.findAll();

        return types.stream()
                .map(w -> new WorkTypeDto(w.getId(), w.getCode(), w.getName(), w.getDescription(), w.isActive()))
                .toList();
    }

    @Transactional
    public WorkTypeDto create(WorkTypeDto dto) {
        if (workTypeRepository.existsByName(dto.name())) {
            throw new DictionaryEntityAlreadyExistsException("Тип работы", dto.name());
        }
        WorkType workType = new WorkType();
        workType.setCode(normalizeCode(dto.code() != null ? dto.code() : dto.name()));
        workType.setName(dto.name());
        workType.setDescription(dto.description());
        workType.setActive(true);

        WorkType saved = workTypeRepository.save(workType);
        return new WorkTypeDto(saved.getId(), saved.getCode(), saved.getName(), saved.getDescription(), saved.isActive());
    }

    @Transactional
    public WorkTypeDto update(UUID id, WorkTypeDto dto) {
        WorkType workType = workTypeRepository.findById(id)
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Тип работы", id));

        workType.setName(dto.name());
        workType.setDescription(dto.description());
        workType.setActive(dto.isActive());

        return new WorkTypeDto(workType.getId(), workType.getCode(), workType.getName(), workType.getDescription(), workType.isActive());
    }

    @Transactional
    public void deleteById(UUID id) {
        WorkType workType = workTypeRepository.findById(id)
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Тип работы", id));

        workType.setActive(false);
        workTypeRepository.delete(workType);
    }

    private String normalizeCode(String value) {
        return value.trim().toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }
}
