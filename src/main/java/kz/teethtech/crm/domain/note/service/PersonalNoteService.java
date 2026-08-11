package kz.teethtech.crm.domain.note.service;

import jakarta.persistence.EntityManager;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.note.dto.PersonalNoteDto;
import kz.teethtech.crm.domain.note.dto.PersonalNoteRequest;
import kz.teethtech.crm.domain.note.entity.PersonalNote;
import kz.teethtech.crm.domain.note.exception.PersonalNoteBusinessException;
import kz.teethtech.crm.domain.note.exception.PersonalNoteNotFoundException;
import kz.teethtech.crm.domain.note.repository.PersonalNoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PersonalNoteService {

    private final PersonalNoteRepository notes;
    private final EntityManager entityManager;

    @Value("${app.personal-notes.retention-days:30}")
    private int retentionDays;

    @Value("${app.personal-notes.max-active-per-user:100}")
    private int maxActivePerUser;

    @Transactional(readOnly = true)
    public Page<PersonalNoteDto> getMine(UUID userId, String query, Pageable pageable) {
        int page = Math.max(pageable.getPageNumber(), 0);
        int size = Math.min(Math.max(pageable.getPageSize(), 1), 50);
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return notes.searchMine(userId, normalizedQuery, ZonedDateTime.now(), PageRequest.of(page, size))
                .map(this::toDto);
    }

    @Transactional
    public PersonalNoteDto create(UUID userId, PersonalNoteRequest request) {
        validateNotEmpty(request);
        ZonedDateTime now = ZonedDateTime.now();
        if (notes.countByOwner_IdAndExpiresAtAfter(userId, now) >= maxActivePerUser) {
            throw new PersonalNoteBusinessException("Достигнут лимит личных заметок: " + maxActivePerUser);
        }
        PersonalNote note = new PersonalNote();
        note.setOwner(entityManager.getReference(User.class, userId));
        apply(note, request, now);
        return toDto(notes.save(note));
    }

    @Transactional
    public PersonalNoteDto update(UUID userId, UUID noteId, PersonalNoteRequest request) {
        validateNotEmpty(request);
        ZonedDateTime now = ZonedDateTime.now();
        PersonalNote note = notes.findByIdAndOwner_IdAndExpiresAtAfter(noteId, userId, now)
                .orElseThrow(() -> new PersonalNoteNotFoundException(noteId));
        apply(note, request, now);
        return toDto(note);
    }

    @Transactional
    public void delete(UUID userId, UUID noteId) {
        PersonalNote note = notes.findByIdAndOwner_IdAndExpiresAtAfter(noteId, userId, ZonedDateTime.now())
                .orElseThrow(() -> new PersonalNoteNotFoundException(noteId));
        notes.delete(note);
    }

    @Scheduled(cron = "${app.personal-notes.cleanup-cron:0 15 3 * * *}")
    @Transactional
    public void cleanupExpired() {
        int removed = notes.deleteExpired(ZonedDateTime.now());
        if (removed > 0) {
            log.info("Удалено просроченных личных заметок: {}", removed);
        }
    }

    private void apply(PersonalNote note, PersonalNoteRequest request, ZonedDateTime now) {
        note.setTitle(trimToNull(request.title()));
        note.setContent(trimToNull(request.content()));
        note.setExpiresAt(now.plusDays(retentionDays));
    }

    private void validateNotEmpty(PersonalNoteRequest request) {
        if (request == null || (trimToNull(request.title()) == null && trimToNull(request.content()) == null)) {
            throw new PersonalNoteBusinessException("Заметка не должна быть пустой");
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private PersonalNoteDto toDto(PersonalNote note) {
        return new PersonalNoteDto(note.getId(), note.getTitle(), note.getContent(), note.getExpiresAt(),
                note.getCreatedAt(), note.getUpdatedAt());
    }
}
