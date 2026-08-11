package kz.teethtech.crm.domain.chat.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.teethtech.crm.domain.chat.dto.*;
import kz.teethtech.crm.domain.chat.service.*;
import kz.teethtech.crm.domain.storage.dto.PresignedUrlResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.ZonedDateTime;
import java.util.*;

@RestController @RequestMapping("chats") @RequiredArgsConstructor
@Tag(name = "11. Внутренний чат", description = "Личные и групповые диалоги, история и вложения")
@SecurityRequirement(name = "Bearer Authentication")
public class ChatController {
    private final ChatService chats;
    private final ChatFileService files;

    @PostMapping("/direct")
    @Operation(summary = "Открыть или создать личный диалог")
    public ChatSummaryDto direct(@AuthenticationPrincipal(expression = "id") UUID userId,
                                 @Valid @RequestBody CreateDirectChatRequest request) {
        return chats.getOrCreateDirect(userId, request.userId());
    }

    @PostMapping("/groups")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать групповой чат")
    public ChatSummaryDto group(@AuthenticationPrincipal(expression = "id") UUID userId,
                                @Valid @RequestBody CreateGroupChatRequest request) {
        return chats.createGroup(userId, request);
    }

    @GetMapping
    @Operation(summary = "Список чатов с последним сообщением и счётчиком непрочитанных")
    public List<ChatSummaryDto> list(@AuthenticationPrincipal(expression = "id") UUID userId) {
        return chats.getChats(userId);
    }

    @GetMapping("/{conversationId}/members")
    @Operation(summary = "Получить участников чата")
    public List<ChatMemberDto> members(@AuthenticationPrincipal(expression = "id") UUID userId,
                                       @PathVariable UUID conversationId) {
        return chats.getMembers(userId, conversationId);
    }

    @PostMapping("/{conversationId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Добавить участников в группу")
    public void addMembers(@AuthenticationPrincipal(expression = "id") UUID userId,
                           @PathVariable UUID conversationId, @Valid @RequestBody AddChatMembersRequest request) {
        chats.addMembers(userId, conversationId, request.userIds());
    }

    @DeleteMapping("/{conversationId}/members/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить участника из группы")
    public void removeMember(@AuthenticationPrincipal(expression = "id") UUID userId,
                             @PathVariable UUID conversationId, @PathVariable UUID memberId) {
        chats.removeMember(userId, conversationId, memberId);
    }

    @PatchMapping("/{conversationId}")
    @Operation(summary = "Переименовать групповой чат")
    public ChatSummaryDto rename(@AuthenticationPrincipal(expression = "id") UUID userId,
                                 @PathVariable UUID conversationId, @Valid @RequestBody RenameGroupRequest request) {
        return chats.renameGroup(userId, conversationId, request.title());
    }

    @GetMapping("/{conversationId}/messages")
    @Operation(summary = "История сообщений с keyset-пагинацией")
    public ChatPageDto messages(@AuthenticationPrincipal(expression = "id") UUID userId,
                                @PathVariable UUID conversationId,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime before,
                                @RequestParam(defaultValue = "50") int size) {
        return chats.getMessages(userId, conversationId, before, size);
    }

    @PostMapping("/{conversationId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Отправить текстовое сообщение")
    public ChatMessageDto send(@AuthenticationPrincipal(expression = "id") UUID userId,
                               @PathVariable UUID conversationId,
                               @Valid @RequestBody SendMessageRequest request) {
        return chats.send(userId, conversationId, request);
    }

    @PostMapping(value = "/{conversationId}/messages/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Отправить изображение или файл")
    public ChatMessageDto file(@AuthenticationPrincipal(expression = "id") UUID userId,
                               @PathVariable UUID conversationId,
                               @RequestPart MultipartFile file,
                               @RequestParam(required = false) String text,
                               @RequestParam(required = false) UUID replyToId) {
        return files.upload(userId, conversationId, text, replyToId, file);
    }

    @GetMapping("/{conversationId}/attachments/{attachmentId}/url")
    @Operation(summary = "Получить временную ссылку на вложение")
    public PresignedUrlResponse fileUrl(@AuthenticationPrincipal(expression = "id") UUID userId,
                                        @PathVariable UUID conversationId, @PathVariable UUID attachmentId) {
        return files.getUrl(userId, conversationId, attachmentId);
    }

    @PostMapping("/{conversationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Отметить чат прочитанным")
    public void read(@AuthenticationPrincipal(expression = "id") UUID userId, @PathVariable UUID conversationId) {
        chats.markRead(userId, conversationId);
    }
}
