package kz.teethtech.crm.domain.chat.repository;

import kz.teethtech.crm.domain.chat.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.ZonedDateTime;
import java.util.*;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
    @Query("""
        select m.id from ChatMessage m
        where m.conversation.id = :conversationId
        order by m.createdAt desc, m.id desc
        """)
    List<UUID> findFirstPageIds(@Param("conversationId") UUID conversationId, Pageable pageable);

    @Query("""
        select m.id from ChatMessage m
        where m.conversation.id = :conversationId
          and m.createdAt < :before
        order by m.createdAt desc, m.id desc
        """)
    List<UUID> findPageIdsBefore(@Param("conversationId") UUID conversationId,
                                 @Param("before") ZonedDateTime before, Pageable pageable);

    @EntityGraph(attributePaths = {"sender", "replyTo"})
    @Query("select m from ChatMessage m where m.id in :ids")
    List<ChatMessage> findDetails(@Param("ids") Collection<UUID> ids);

    boolean existsByIdAndConversation_Id(UUID id, UUID conversationId);
}
