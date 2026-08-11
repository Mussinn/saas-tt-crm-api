package kz.teethtech.crm.domain.note.service;

import jakarta.persistence.EntityManager;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.note.dto.PersonalNoteRequest;
import kz.teethtech.crm.domain.note.entity.PersonalNote;
import kz.teethtech.crm.domain.note.exception.PersonalNoteBusinessException;
import kz.teethtech.crm.domain.note.exception.PersonalNoteNotFoundException;
import kz.teethtech.crm.domain.note.repository.PersonalNoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PersonalNoteServiceTest {

    private final PersonalNoteRepository repository = mock(PersonalNoteRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final PersonalNoteService service = new PersonalNoteService(repository, entityManager);

    @BeforeEach
    void configure() {
        ReflectionTestUtils.setField(service, "retentionDays", 30);
        ReflectionTestUtils.setField(service, "maxActivePerUser", 100);
    }

    @Test
    void createMakesPrivateNoteAndSetsExpiry() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        when(entityManager.getReference(User.class, userId)).thenReturn(user);
        when(repository.countByOwner_IdAndExpiresAtAfter(any(), any())).thenReturn(0L);
        when(repository.save(any())).thenAnswer(invocation -> {
            PersonalNote note = invocation.getArgument(0);
            note.setId(UUID.randomUUID());
            note.setCreatedAt(ZonedDateTime.now());
            note.setUpdatedAt(ZonedDateTime.now());
            return note;
        });

        ZonedDateTime before = ZonedDateTime.now().plusDays(29);
        var result = service.create(userId, new PersonalNoteRequest("  План  ", "  Позвонить врачу  "));

        assertThat(result.title()).isEqualTo("План");
        assertThat(result.content()).isEqualTo("Позвонить врачу");
        assertThat(result.expiresAt()).isAfter(before);
    }

    @Test
    void updateCannotAccessAnotherUsersNote() {
        UUID noteId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(repository.findByIdAndOwner_IdAndExpiresAtAfter(any(), any(), any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(
                userId, noteId, new PersonalNoteRequest("Заголовок", "Текст")))
                .isInstanceOf(PersonalNoteNotFoundException.class);
    }

    @Test
    void emptyNoteIsRejected() {
        assertThatThrownBy(() -> service.create(
                UUID.randomUUID(), new PersonalNoteRequest(" ", "  ")))
                .isInstanceOf(PersonalNoteBusinessException.class);
    }

    @Test
    void cleanupHardDeletesExpiredNotes() {
        when(repository.deleteExpired(any())).thenReturn(3);

        service.cleanupExpired();

        verify(repository).deleteExpired(any());
    }
}
