package kz.teethtech.crm.domain.note.repository;

import kz.teethtech.crm.domain.note.entity.PersonalNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

public interface PersonalNoteRepository extends JpaRepository<PersonalNote, UUID> {

    @Query("""
        select note
        from PersonalNote note
        where note.owner.id = :ownerId
          and note.expiresAt > :now
          and (
            :query = ''
            or lower(coalesce(note.title, '')) like concat('%', :query, '%')
            or lower(coalesce(note.content, '')) like concat('%', :query, '%')
          )
        order by note.updatedAt desc
        """)
    Page<PersonalNote> searchMine(@Param("ownerId") UUID ownerId,
                                  @Param("query") String query,
                                  @Param("now") ZonedDateTime now,
                                  Pageable pageable);

    Optional<PersonalNote> findByIdAndOwner_IdAndExpiresAtAfter(UUID id, UUID ownerId, ZonedDateTime now);

    long countByOwner_IdAndExpiresAtAfter(UUID ownerId, ZonedDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from PersonalNote note where note.expiresAt <= :now")
    int deleteExpired(@Param("now") ZonedDateTime now);
}
