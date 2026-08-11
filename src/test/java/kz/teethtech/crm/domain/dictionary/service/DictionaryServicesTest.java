package kz.teethtech.crm.domain.dictionary.service;

import kz.teethtech.crm.domain.dictionary.dto.ColorDto;
import kz.teethtech.crm.domain.dictionary.dto.WorkTypeDto;
import kz.teethtech.crm.domain.dictionary.entity.Color;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityAlreadyExistsException;
import kz.teethtech.crm.domain.dictionary.exception.DictionaryEntityNotFoundException;
import kz.teethtech.crm.domain.dictionary.repository.ColorRepository;
import kz.teethtech.crm.domain.dictionary.repository.WorkTypeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DictionaryServicesTest {

    @Mock private WorkTypeRepository workTypeRepository;
    @Mock private ColorRepository colorRepository;

    @InjectMocks private WorkTypeService workTypeService;
    @InjectMocks private ColorService colorService;

    @Test
    void workTypeCreateAndGetAll() {
        when(workTypeRepository.existsByName("Коронка")).thenReturn(false);
        when(workTypeRepository.save(any(WorkType.class))).thenAnswer(inv -> {
            WorkType wt = inv.getArgument(0);
            wt.setId(UUID.randomUUID());
            return wt;
        });

        WorkTypeDto created = workTypeService.create(new WorkTypeDto(null, "Коронка", "desc", true));
        assertThat(created.name()).isEqualTo("Коронка");

        WorkType wt = new WorkType();
        wt.setId(UUID.randomUUID());
        wt.setName("Коронка");
        wt.setActive(true);
        when(workTypeRepository.findAllByIsActiveTrue()).thenReturn(List.of(wt));
        assertThat(workTypeService.getAll(true)).hasSize(1);
    }

    @Test
    void workTypeCreateDuplicateThrows() {
        when(workTypeRepository.existsByName("X")).thenReturn(true);
        assertThatThrownBy(() -> workTypeService.create(new WorkTypeDto(null, "X", null, true)))
                .isInstanceOf(DictionaryEntityAlreadyExistsException.class);
    }

    @Test
    void workTypeUpdateAndDelete() {
        UUID id = UUID.randomUUID();
        WorkType wt = new WorkType();
        wt.setId(id);
        wt.setName("Old");
        wt.setActive(true);
        when(workTypeRepository.findById(id)).thenReturn(Optional.of(wt));

        WorkTypeDto updated = workTypeService.update(id, new WorkTypeDto(id, "New", "d", false));
        assertThat(updated.name()).isEqualTo("New");
        assertThat(updated.isActive()).isFalse();

        workTypeService.deleteById(id);
        assertThat(wt.isActive()).isFalse();
        verify(workTypeRepository).delete(wt);
    }

    @Test
    void workTypeNotFound() {
        UUID id = UUID.randomUUID();
        when(workTypeRepository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> workTypeService.deleteById(id))
                .isInstanceOf(DictionaryEntityNotFoundException.class);
    }

    @Test
    void colorCrud() {
        when(colorRepository.existsByCode("A1")).thenReturn(false);
        when(colorRepository.save(any(Color.class))).thenAnswer(inv -> {
            Color c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        ColorDto created = colorService.create(new ColorDto(null, "A1", "A1", true));
        assertThat(created.code()).isEqualTo("A1");

        UUID id = created.id();
        Color existing = new Color();
        existing.setId(id);
        existing.setCode("A1");
        existing.setName("A1");
        existing.setActive(true);
        when(colorRepository.findById(id)).thenReturn(Optional.of(existing));

        colorService.update(id, new ColorDto(id, "A2", "A2", true));
        assertThat(existing.getCode()).isEqualTo("A2");

        colorService.deleteById(id);
        verify(colorRepository).delete(existing);
        assertThat(existing.isActive()).isFalse();
    }

    @Test
    void colorDuplicateThrows() {
        when(colorRepository.existsByCode("A1")).thenReturn(true);
        assertThatThrownBy(() -> colorService.create(new ColorDto(null, "A1", "n", true)))
                .isInstanceOf(DictionaryEntityAlreadyExistsException.class);
    }
}
