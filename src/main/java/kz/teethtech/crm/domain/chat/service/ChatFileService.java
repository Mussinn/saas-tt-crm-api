package kz.teethtech.crm.domain.chat.service;

import kz.teethtech.crm.domain.chat.dto.*;
import kz.teethtech.crm.domain.chat.entity.*;
import kz.teethtech.crm.domain.chat.exception.InvalidChatRequestException;
import kz.teethtech.crm.domain.chat.repository.ChatAttachmentRepository;
import kz.teethtech.crm.domain.storage.client.CustomMinioClient;
import kz.teethtech.crm.domain.storage.dto.PresignedUrlResponse;
import kz.teethtech.crm.domain.storage.exception.MinioOperationException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.util.*;

@Service @RequiredArgsConstructor
public class ChatFileService {
    private final CustomMinioClient minio;
    private final ChatAttachmentRepository attachments;
    private final ChatService chats;
    private final ChatEventPublisher events;

    @Value("${minio.bucket-name}") private String bucket;
    @Value("${app.chat.max-file-size-mb:25}") private long maxFileSizeMb;
    @Value("${upload.presigned-url-expiry-seconds:3600}") private int urlExpiry;
    @Value("${upload.allowed-content-types:image/jpeg,image/png,image/webp,application/pdf,video/mp4,application/octet-stream}")
    private List<String> allowedTypes;

    @Transactional
    public ChatMessageDto upload(UUID userId, UUID conversationId, String text, UUID replyToId, MultipartFile file) {
        validate(file);
        ChatMessage message = chats.createMessage(userId, conversationId, text, replyToId);
        String safeName = sanitize(file.getOriginalFilename());
        String path = "chat/" + conversationId + "/" + message.getId() + "/" + UUID.randomUUID() + "-" + safeName;
        try (InputStream stream = file.getInputStream()) {
            minio.putObject(bucket, path, stream, file.getSize(), file.getContentType());
            ChatAttachment attachment = new ChatAttachment();
            attachment.setMessage(message);
            attachment.setFileName(safeName);
            attachment.setStoragePath(path);
            attachment.setContentType(file.getContentType());
            attachment.setFileSize(file.getSize());
            attachment = attachments.save(attachment);
            ChatAttachmentDto fileDto = new ChatAttachmentDto(attachment.getId(), safeName,
                    attachment.getContentType(), attachment.getFileSize());
            ChatMessageDto dto = chats.toDto(message, List.of(fileDto));
            events.publish(ChatEvent.message(dto));
            return dto;
        } catch (Exception exception) {
            throw new MinioOperationException("Не удалось загрузить вложение чата", exception);
        }
    }

    @Transactional(readOnly = true)
    public PresignedUrlResponse getUrl(UUID userId, UUID conversationId, UUID attachmentId) {
        chats.requireParticipant(conversationId, userId);
        ChatAttachment attachment = attachments.findByIdAndMessage_Conversation_Id(attachmentId, conversationId)
                .orElseThrow(() -> new InvalidChatRequestException("Вложение не найдено в этом чате"));
        try {
            return new PresignedUrlResponse(minio.getPresignedUrl(bucket, attachment.getStoragePath(), urlExpiry), urlExpiry);
        } catch (Exception exception) {
            throw new MinioOperationException("Не удалось получить ссылку на вложение", exception);
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new InvalidChatRequestException("Файл не выбран");
        if (file.getSize() > maxFileSizeMb * 1024 * 1024)
            throw new InvalidChatRequestException("Файл превышает " + maxFileSizeMb + " MB");
        if (file.getContentType() == null || !allowedTypes.contains(file.getContentType()))
            throw new InvalidChatRequestException("Тип файла не разрешён: " + file.getContentType());
    }
    private String sanitize(String name) {
        String value = name == null ? "file" : name.replaceAll("[\\\\/]", "_").replaceAll("[\\p{Cntrl}]", "").trim();
        return value.isEmpty() ? "file" : value.substring(0, Math.min(value.length(), 200));
    }
}
