package kz.teethtech.crm.domain.chat.service;

import kz.teethtech.crm.domain.chat.dto.*;
import kz.teethtech.crm.domain.chat.entity.*;
import kz.teethtech.crm.domain.chat.exception.ChatAccessDeniedException;
import kz.teethtech.crm.domain.chat.repository.*;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.ZonedDateTime;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {
    @Mock ChatConversationRepository conversations;
    @Mock ChatParticipantRepository participants;
    @Mock ChatMessageRepository messages;
    @Mock ChatAttachmentRepository attachments;
    @Mock UserRepository users;
    @Mock ChatEventPublisher events;
    @InjectMocks ChatService service;

    @Test
    void rejectsHistoryForNonParticipant() {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(conversations.existsById(chatId)).thenReturn(true);
        when(participants.existsByConversation_IdAndUser_Id(chatId, userId)).thenReturn(false);

        assertThatThrownBy(() -> service.getMessages(userId, chatId, null, 50))
                .isInstanceOf(ChatAccessDeniedException.class);
        verifyNoInteractions(messages, attachments);
    }

    @Test
    void loadsMessagePageAndAttachmentsInBatches() {
        UUID chatId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        ZonedDateTime createdAt = ZonedDateTime.now();
        ChatConversation conversation = new ChatConversation();
        conversation.setId(chatId);
        kz.teethtech.crm.domain.identity.entity.User sender = new kz.teethtech.crm.domain.identity.entity.User();
        sender.setId(userId);
        sender.setName("User");
        ChatMessage message = new ChatMessage();
        message.setId(messageId);
        message.setConversation(conversation);
        message.setSender(sender);
        message.setText("hello");
        message.setCreatedAt(createdAt);

        when(conversations.existsById(chatId)).thenReturn(true);
        when(participants.existsByConversation_IdAndUser_Id(chatId, userId)).thenReturn(true);
        when(messages.findFirstPageIds(eq(chatId), any())).thenReturn(List.of(messageId));
        when(messages.findDetails(List.of(messageId))).thenReturn(List.of(message));
        when(attachments.findByMessage_IdIn(List.of(messageId))).thenReturn(List.of());

        ChatPageDto page = service.getMessages(userId, chatId, null, 50);

        assertThat(page.content()).singleElement().extracting(ChatMessageDto::text).isEqualTo("hello");
        assertThat(page.hasMore()).isFalse();
        verify(messages, times(1)).findDetails(any());
        verify(attachments, times(1)).findByMessage_IdIn(any());
    }
}
