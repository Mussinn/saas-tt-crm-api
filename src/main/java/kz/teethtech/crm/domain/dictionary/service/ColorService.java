package kz.teethtech.crm.domain.dictionary.service;

import kz.teethtech.crm.domain.dictionary.dto.ColorDto;
import kz.teethtech.crm.domain.dictionary.entity.Color;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityAlreadyExistsException;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ColorService {

    private final ColorRepository colorRepository;

    @Transactional(readOnly = true)
    public List<ColorDto> getAll(Boolean activeOnly) {
        List<Color> colors = (activeOnly != null && activeOnly)
                ? colorRepository.findAllByIsActiveTrue()
                : colorRepository.findAll();

        return colors.stream()
                .map(c -> new ColorDto(c.getId(), c.getCode(), c.getName(), c.isActive()))
                .toList();
    }

    @Transactional
    public ColorDto create(ColorDto dto) {
        if (colorRepository.existsByCode(dto.code())) {
            throw new DictionaryEntityAlreadyExistsException("Цвет с таким кодом уже существует", dto.code());
        }
        Color color = new Color();
        color.setCode(dto.code());
        color.setName(dto.name());
        color.setActive(true);

        Color saved = colorRepository.save(color);
        return new ColorDto(saved.getId(), saved.getCode(), saved.getName(), saved.isActive());
    }

    @Transactional
    public ColorDto update(UUID id, ColorDto dto) {
        Color color = colorRepository.findById(id)
                .orElseThrow(() -> new DictionaryEntityNotFoundException("Цвет", id));

        color.setCode(dto.code());
        color.setName(dto.name());
        color.setActive(dto.isActive());

        return new ColorDto(color.getId(), color.getCode(), color.getName(), color.isActive());
    }

    @Transactional
    public void deleteById(UUID id) {
        Color color = colorRepository.findById(id).orElseThrow(() -> new DictionaryEntityNotFoundException("Цвет", id));
        color.setActive(false);
        colorRepository.delete(color);
    }
}
