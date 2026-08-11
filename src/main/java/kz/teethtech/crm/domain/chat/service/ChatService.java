package kz.teethtech.crm.domain.chat.service;

import kz.teethtech.crm.domain.chat.dto.*;
import kz.teethtech.crm.domain.chat.entity.*;
import kz.teethtech.crm.domain.chat.exception.*;
import kz.teethtech.crm.domain.chat.repository.*;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.exception.UserNotFoundException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class ChatService {
    private final ChatConversationRepository conversations;
    private final ChatParticipantRepository participants;
    private final ChatMessageRepository messages;
    private final ChatAttachmentRepository attachments;
    private final UserRepository users;
    private final ChatEventPublisher events;

    @Transactional
    public ChatSummaryDto getOrCreateDirect(UUID currentUserId, UUID otherUserId) {
        if (currentUserId.equals(otherUserId)) throw new InvalidChatRequestException("Нельзя создать чат с самим собой");
        User current = user(currentUserId);
        User other = user(otherUserId);
        String key = directKey(currentUserId, otherUserId);
        ChatConversation conversation = conversations.findByDirectKey(key).orElseGet(() -> {
            ChatConversation created = new ChatConversation();
            created.setType(ConversationType.DIRECT);
            created.setDirectKey(key);
            created.setCreatedBy(current);
            created = conversations.save(created);
            participants.save(participant(created, current, ParticipantRole.MEMBER));
            participants.save(participant(created, other, ParticipantRole.MEMBER));
            return created;
        });
        return new ChatSummaryDto(conversation.getId(), conversation.getType(), other.getName(), null, null, 0);
    }

    @Transactional
    public ChatSummaryDto createGroup(UUID currentUserId, CreateGroupChatRequest request) {
        User owner = user(currentUserId);
        Set<UUID> ids = new HashSet<>(request.memberIds());
        ids.remove(currentUserId);
        List<User> members = users.findAllById(ids);
        if (members.size() != ids.size()) throw new InvalidChatRequestException("Один или несколько участников не найдены");
        ChatConversation conversation = new ChatConversation();
        conversation.setType(ConversationType.GROUP);
        conversation.setTitle(request.title().trim());
        conversation.setCreatedBy(owner);
        ChatConversation saved = conversations.save(conversation);
        participants.save(participant(saved, owner, ParticipantRole.OWNER));
        members.forEach(member -> participants.save(participant(saved, member, ParticipantRole.MEMBER)));
        return new ChatSummaryDto(saved.getId(), saved.getType(), saved.getTitle(), null, null, 0);
    }

    @Transactional(readOnly = true)
    public List<ChatSummaryDto> getChats(UUID userId) {
        return conversations.findSummaries(userId).stream().map(row -> new ChatSummaryDto(
                row.getId(), ConversationType.valueOf(row.getType()), row.getTitle(), row.getLastMessage(),
                row.getLastMessageAt() == null ? null : row.getLastMessageAt().atZone(ZoneId.systemDefault()),
                row.getUnreadCount())).toList();
    }

    @Transactional(readOnly = true)
    public ChatPageDto getMessages(UUID userId, UUID conversationId, ZonedDateTime before, int requestedSize) {
        requireParticipant(conversationId, userId);
        int size = Math.max(1, Math.min(requestedSize, 100));
        PageRequest page = PageRequest.of(0, size + 1);
        List<UUID> ids = before == null
                ? messages.findFirstPageIds(conversationId, page)
                : messages.findPageIdsBefore(conversationId, before, page);
        boolean hasMore = ids.size() > size;
        List<UUID> pageIds = hasMore ? ids.subList(0, size) : ids;
        if (pageIds.isEmpty()) return new ChatPageDto(List.of(), false, null);

        Map<UUID, ChatMessage> details = messages.findDetails(pageIds).stream()
                .collect(Collectors.toMap(ChatMessage::getId, Function.identity()));
        Map<UUID, List<ChatAttachmentDto>> files = attachments.findByMessage_IdIn(pageIds).stream()
                .collect(Collectors.groupingBy(a -> a.getMessage().getId(),
                        Collectors.mapping(this::attachmentDto, Collectors.toList())));
        List<ChatMessageDto> content = pageIds.stream().map(details::get)
                .map(m -> toDto(m, files.getOrDefault(m.getId(), List.of()))).toList();
        ZonedDateTime next = content.get(content.size() - 1).createdAt();
        return new ChatPageDto(content, hasMore, next);
    }

    @Transactional
    public ChatMessageDto send(UUID userId, UUID conversationId, SendMessageRequest request) {
        String text = request.text() == null ? null : request.text().trim();
        if (text == null || text.isEmpty()) throw new InvalidChatRequestException("Сообщение не может быть пустым");
        ChatMessage saved = createMessage(userId, conversationId, text, request.replyToId());
        ChatMessageDto dto = toDto(saved, List.of());
        events.publish(ChatEvent.message(dto));
        return dto;
    }

    @Transactional
    public ChatMessage createMessage(UUID userId, UUID conversationId, String text, UUID replyToId) {
        requireParticipant(conversationId, userId);
        ChatConversation conversation = conversations.findById(conversationId)
                .orElseThrow(() -> new ChatNotFoundException(conversationId));
        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setSender(user(userId));
        message.setText(text == null || text.isBlank() ? null : text.trim());
        if (replyToId != null) {
            if (!messages.existsByIdAndConversation_Id(replyToId, conversationId))
                throw new InvalidChatRequestException("Ответ ссылается на сообщение из другого чата");
            message.setReplyTo(messages.getReferenceById(replyToId));
        }
        ChatMessage saved = messages.save(message);
        conversations.save(conversation);
        return saved;
    }

    @Transactional
    public void markRead(UUID userId, UUID conversationId) {
        requireParticipant(conversationId, userId);
        participants.markRead(conversationId, userId, ZonedDateTime.now());
        events.publish(ChatEvent.read(conversationId, userId));
    }

    @Transactional(readOnly = true)
    public List<ChatMemberDto> getMembers(UUID userId, UUID conversationId) {
        requireParticipant(conversationId, userId);
        return participants.findByConversation_IdOrderByJoinedAtAsc(conversationId).stream()
                .map(p -> new ChatMemberDto(p.getUser().getId(), p.getUser().getName(), p.getRole(), p.getJoinedAt()))
                .toList();
    }

    @Transactional
    public void addMembers(UUID userId, UUID conversationId, Set<UUID> memberIds) {
        ChatConversation conversation = requireGroupAdmin(conversationId, userId);
        Set<UUID> existingIds = new HashSet<>(participants.findUserIds(conversationId));
        Set<UUID> newIds = memberIds.stream().filter(id -> !existingIds.contains(id)).collect(Collectors.toSet());
        List<User> newUsers = users.findAllById(newIds);
        if (newUsers.size() != newIds.size()) throw new InvalidChatRequestException("Один или несколько участников не найдены");
        newUsers.forEach(member -> participants.save(participant(conversation, member, ParticipantRole.MEMBER)));
        events.publish(ChatEvent.updated(conversationId, null));
    }

    @Transactional
    public void removeMember(UUID userId, UUID conversationId, UUID memberId) {
        requireGroupAdmin(conversationId, userId);
        ChatParticipant member = participants.findByConversation_IdAndUser_Id(conversationId, memberId)
                .orElseThrow(() -> new InvalidChatRequestException("Пользователь не состоит в группе"));
        if (member.getRole() == ParticipantRole.OWNER)
            throw new InvalidChatRequestException("Владельца группы нельзя удалить");
        participants.delete(member);
        events.publish(ChatEvent.updated(conversationId, memberId));
    }

    @Transactional
    public ChatSummaryDto renameGroup(UUID userId, UUID conversationId, String title) {
        ChatConversation conversation = requireGroupAdmin(conversationId, userId);
        conversation.setTitle(title.trim());
        conversations.save(conversation);
        events.publish(ChatEvent.updated(conversationId, null));
        return new ChatSummaryDto(conversation.getId(), conversation.getType(), conversation.getTitle(), null, null, 0);
    }

    public void requireParticipant(UUID conversationId, UUID userId) {
        if (!conversations.existsById(conversationId)) throw new ChatNotFoundException(conversationId);
        if (!participants.existsByConversation_IdAndUser_Id(conversationId, userId)) throw new ChatAccessDeniedException();
    }

    private ChatConversation requireGroupAdmin(UUID conversationId, UUID userId) {
        ChatConversation conversation = conversations.findById(conversationId)
                .orElseThrow(() -> new ChatNotFoundException(conversationId));
        if (conversation.getType() != ConversationType.GROUP)
            throw new InvalidChatRequestException("Операция доступна только для группового чата");
        ChatParticipant participant = participants.findByConversation_IdAndUser_Id(conversationId, userId)
                .orElseThrow(ChatAccessDeniedException::new);
        if (participant.getRole() != ParticipantRole.OWNER && participant.getRole() != ParticipantRole.ADMIN)
            throw new ChatAccessDeniedException();
        return conversation;
    }

    public ChatMessageDto toDto(ChatMessage message, List<ChatAttachmentDto> files) {
        return new ChatMessageDto(message.getId(), message.getConversation().getId(), message.getSender().getId(),
                message.getSender().getName(), message.getDeletedAt() == null ? message.getText() : null,
                message.getReplyTo() == null ? null : message.getReplyTo().getId(), message.getCreatedAt(),
                message.getEditedAt(), message.getDeletedAt() != null, files);
    }

    private ChatAttachmentDto attachmentDto(ChatAttachment a) {
        return new ChatAttachmentDto(a.getId(), a.getFileName(), a.getContentType(), a.getFileSize());
    }
    private User user(UUID id) { return users.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new UserNotFoundException(id)); }
    private ChatParticipant participant(ChatConversation c, User u, ParticipantRole role) {
        ChatParticipant p = new ChatParticipant(); p.setConversation(c); p.setUser(u); p.setRole(role); return p;
    }
    private String directKey(UUID a, UUID b) { return a.compareTo(b) < 0 ? a + ":" + b : b + ":" + a; }
}
