package kz.teethtech.crm.domain.storage.exception;

import kz.teethtech.crm.shared.exception.DomainBusinessException;

import java.util.UUID;

public class UploadSessionExpiredException extends DomainBusinessException {
    public UploadSessionExpiredException(UUID taskId, String fileId) {
        super(String.format("Сессия загрузки файла [%s] для задачи %s не найдена в Redis или истекла.", fileId, taskId));
    }
}