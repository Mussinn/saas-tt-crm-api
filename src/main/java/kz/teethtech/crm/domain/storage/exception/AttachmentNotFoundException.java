package kz.teethtech.crm.domain.storage.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

import java.util.UUID;

public class AttachmentNotFoundException extends DomainBusinessException {
    public AttachmentNotFoundException(UUID attachmentId) {
        super(String.format("Файл с ID [%s] не найден в системе или был удален.", attachmentId));
    }
}