package kz.teethtech.crm.domain.chat.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.ZonedDateTime;
import java.util.UUID;

@Entity @Table(name = "t_chat_attachments")
@Getter @Setter
public class ChatAttachment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "message_id")
    private ChatMessage message;
    @Column(name = "file_name", nullable = false) private String fileName;
    @Column(name = "storage_path", nullable = false, unique = true, length = 700) private String storagePath;
    @Column(name = "content_type", nullable = false, length = 120) private String contentType;
    @Column(name = "file_size", nullable = false) private long fileSize;
    @CreationTimestamp @Column(name = "created_at", nullable = false, updatable = false)
    private ZonedDateTime createdAt;
}
