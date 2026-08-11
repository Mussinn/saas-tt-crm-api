package kz.teethtech.crm.domain.storage.repository;

import kz.teethtech.crm.domain.storage.entity.Attachment;
import kz.teethtech.crm.domain.storage.enums.AttachmentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    List<Attachment> findByTaskId(UUID taskId);

    List<Attachment> findByTaskIdAndAttachmentType(UUID taskId, AttachmentType type);

    void deleteByStoragePath(String storagePath);
}