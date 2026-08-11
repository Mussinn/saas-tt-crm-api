package kz.teethtech.crm.domain.storage.service;

import kz.teethtech.crm.domain.storage.client.CustomMinioClient;
import kz.teethtech.crm.domain.storage.dto.*;
import kz.teethtech.crm.domain.storage.entity.Attachment;
import kz.teethtech.crm.domain.storage.enums.AttachmentType;
import kz.teethtech.crm.domain.storage.exception.AttachmentNotFoundException;
import kz.teethtech.crm.domain.storage.exception.MinioOperationException;
import kz.teethtech.crm.domain.storage.exception.UploadSessionExpiredException;
import kz.teethtech.crm.domain.storage.mapper.AttachmentMapper;
import kz.teethtech.crm.domain.storage.repository.AttachmentRepository;
import io.minio.messages.Part;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileUploadService {

    private final CustomMinioClient minioClient;
    private final AttachmentRepository attachmentRepository;
    private final AttachmentMapper attachmentMapper;
    private final StringRedisTemplate redisTemplate;

    @Value("${minio.bucket-name}")
    private String bucket;

    @Value("${upload.max-simple-size-mb:10}")
    private long maxSimpleSizeMb;

    @Value("${upload.max-part-size-mb:100}")
    private long maxPartSizeMb;

    @Value("${upload.presigned-url-expiry-seconds:3600}")
    private int presignedUrlExpirySeconds;

    @Value("${upload.allowed-content-types:image/jpeg,image/png,application/pdf,video/mp4}")
    private List<String> allowedContentTypes;

    private static final long SESSION_TTL_HOURS = 24;

    // Redis ключи для сессии multipart загрузки
    private static final String UPLOAD_ID_KEY    = "upload:uploadId:";
    private static final String PATH_KEY         = "upload:path:";
    private static final String PROGRESS_KEY     = "upload:progress:";
    private static final String PARTS_KEY        = "upload:parts:";
    private static final String TOTAL_PARTS_KEY  = "upload:totalParts:";
    private static final String CONTENT_TYPE_KEY = "upload:contentType:";
    private static final String FILE_NAME_KEY    = "upload:fileName:";
    private static final String TASK_ID_KEY      = "upload:taskId:";

    // ═══════════════════════════════════════════════════════════════════════
    // 1. SIMPLE UPLOAD — файлы < 10MB (скрины, изображения, небольшие PDF)
    // ═══════════════════════════════════════════════════════════════════════

    @Transactional
    public AttachmentResponse simpleUpload(UUID taskId, MultipartFile file, AttachmentType type) {
        validateContentType(file.getContentType());
        validateSimpleFileSize(file.getSize());

        String safeName = sanitizeFileName(file.getOriginalFilename());
        String fileId   = UUID.randomUUID().toString();
        String filePath = buildFilePath(taskId, fileId, safeName);

        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(bucket, filePath, is, file.getSize(), file.getContentType());

            Attachment attachment = Attachment.builder()
                    .taskId(taskId)
                    .fileName(safeName)
                    .storagePath(filePath)
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .attachmentType(type)
                    .build();

            Attachment saved = attachmentRepository.save(attachment);
            log.info("Simple upload complete: taskId={} fileId={} size={}b", taskId, fileId, file.getSize());
            return attachmentMapper.toResponse(saved);

        } catch (Exception e) {
            log.error("simpleUpload failed: taskId={} fileName={}", taskId, safeName, e);
            throw new MinioOperationException("Не удалось загрузить файл", e);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 2. MULTIPART UPLOAD — файлы >= 10MB (видео, 3D-сканы и т.д.)
    // ═══════════════════════════════════════════════════════════════════════

    // ── 2.1 Init ───────────────────────────────────────────────────────────

    public InitUploadResponse initMultipartUpload(UUID taskId, String fileName,
                                                  String contentType, int totalParts) {
        validateContentType(contentType);
        if (totalParts < 1 || totalParts > 10000) {
            throw new IllegalArgumentException("totalParts должен быть от 1 до 10000");
        }

        String safeName = sanitizeFileName(fileName);
        String fileId   = UUID.randomUUID().toString();
        String filePath = buildFilePath(taskId, fileId, safeName);

        String uploadId = null;
        try {
            uploadId = minioClient.initMultipartUpload(bucket, filePath, contentType);

            setWithTtl(UPLOAD_ID_KEY    + fileId, uploadId);
            setWithTtl(TASK_ID_KEY      + fileId, taskId.toString());
            setWithTtl(PATH_KEY         + fileId, filePath);
            setWithTtl(PROGRESS_KEY     + fileId, "0");
            setWithTtl(CONTENT_TYPE_KEY + fileId, contentType);
            setWithTtl(FILE_NAME_KEY    + fileId, safeName);
            setWithTtl(TOTAL_PARTS_KEY  + fileId, String.valueOf(totalParts));

            log.info("Multipart init: taskId={} fileId={} totalParts={}", taskId, fileId, totalParts);
            return new InitUploadResponse(fileId, uploadId, filePath);

        } catch (Exception e) {
            if (uploadId != null) {
                abortUploadSilently(taskId, fileId, filePath, uploadId);
            }
            log.error("initMultipartUpload failed: taskId={} fileName={}", taskId, fileName, e);
            throw new MinioOperationException("Не удалось инициировать загрузку", e);
        }
    }

    // ── 2.2 Upload part ────────────────────────────────────────────────────

    public void uploadPart(UUID taskId, String fileId, int partNumber, MultipartFile file) {
        validateSessionOwner(taskId, fileId);
        if (partNumber < 1 || partNumber > 10000) {
            throw new IllegalArgumentException("partNumber должен быть от 1 до 10000");
        }
        if (file.getSize() > maxPartSizeMb * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "Размер части превышает допустимый: " + maxPartSizeMb + "MB");
        }

        String filePath = getSessionValue(taskId, fileId, PATH_KEY);
        String uploadId = getSessionValue(taskId, fileId, UPLOAD_ID_KEY);

        try (InputStream is = file.getInputStream()) {
            String etag = minioClient.uploadPart(
                    bucket, filePath, is, file.getSize(), uploadId, partNumber);

            redisTemplate.opsForHash().put(PARTS_KEY + fileId, String.valueOf(partNumber), etag);
            redisTemplate.expire(PARTS_KEY + fileId, SESSION_TTL_HOURS, TimeUnit.HOURS);

            // Обновляем прогресс (до 99% — финальный 100% ставится при complete)
            long uploadedParts = redisTemplate.opsForHash().size(PARTS_KEY + fileId);
            String totalStr = redisTemplate.opsForValue().get(TOTAL_PARTS_KEY + fileId);
            if (totalStr != null) {
                double progress = Math.min(
                        (uploadedParts * 100.0) / Long.parseLong(totalStr), 99.0);
                setWithTtl(PROGRESS_KEY + fileId, String.valueOf(progress));
            }

            log.debug("Part {} uploaded: fileId={} etag={}", partNumber, fileId, etag);

        } catch (UploadSessionExpiredException e) {
            throw e;
        } catch (Exception e) {
            log.error("uploadPart failed: fileId={} part={}", fileId, partNumber, e);
            throw new MinioOperationException("Не удалось загрузить часть файла", e);
        }
    }

    // ── 2.3 Complete ───────────────────────────────────────────────────────

    @Transactional
    public AttachmentResponse completeMultipartUpload(UUID taskId, String fileId) {
        validateSessionOwner(taskId, fileId);
        String filePath    = getSessionValue(taskId, fileId, PATH_KEY);
        String uploadId    = getSessionValue(taskId, fileId, UPLOAD_ID_KEY);
        String contentType = redisTemplate.opsForValue().get(CONTENT_TYPE_KEY + fileId);
        String fileName    = redisTemplate.opsForValue().get(FILE_NAME_KEY + fileId);

        Part[] parts = buildParts(fileId);
        if (parts.length == 0) {
            throw new IllegalStateException("Нет загруженных частей для fileId=" + fileId);
        }

        try {
            minioClient.completeUpload(bucket, filePath, uploadId, parts);

            // Получаем точный размер из MinIO после сборки
            long fileSize = minioClient.getObjectSize(bucket, filePath);

            Attachment attachment = Attachment.builder()
                    .taskId(taskId)
                    .fileName(fileName != null ? fileName : fileId)
                    .storagePath(filePath)
                    .contentType(contentType)
                    .fileSize(fileSize)
                    .attachmentType(AttachmentType.FILE)
                    .build();

            Attachment saved = attachmentRepository.save(attachment);
            setWithTtl(PROGRESS_KEY + fileId, "100");
            cleanupSession(fileId);

            log.info("Multipart complete: taskId={} fileId={} size={}b", taskId, fileId, fileSize);
            return attachmentMapper.toResponse(saved);

        } catch (Exception e) {
            log.error("completeMultipartUpload failed: fileId={}", fileId, e);
            abortUploadSilently(taskId, fileId, filePath, uploadId);
            throw new MinioOperationException("Не удалось завершить загрузку", e);
        }
    }

    // ── 2.4 Progress ──────────────────────────────────────────────────────

    public UploadProgressResponse getProgress(UUID taskId, String fileId) {
        validateSessionOwner(taskId, fileId);
        String progressStr = redisTemplate.opsForValue().get(PROGRESS_KEY + fileId);
        String totalStr    = redisTemplate.opsForValue().get(TOTAL_PARTS_KEY + fileId);

        if (progressStr == null) {
            throw new UploadSessionExpiredException(taskId, fileId);
        }

        long uploadedParts = redisTemplate.opsForHash().size(PARTS_KEY + fileId);
        int totalParts = totalStr != null ? Integer.parseInt(totalStr) : 0;

        return new UploadProgressResponse(
                fileId,
                Double.parseDouble(progressStr),
                (int) uploadedParts,
                totalParts
        );
    }

    // ── 2.5 Abort ─────────────────────────────────────────────────────────

    public void abortMultipartUpload(UUID taskId, String fileId) {
        validateSessionOwner(taskId, fileId);
        String filePath = redisTemplate.opsForValue().get(PATH_KEY + fileId);
        String uploadId = redisTemplate.opsForValue().get(UPLOAD_ID_KEY + fileId);
        if (filePath != null && uploadId != null) {
            abortUploadSilently(taskId, fileId, filePath, uploadId);
        }
        cleanupSession(fileId);
        log.info("Multipart aborted: taskId={} fileId={}", taskId, fileId);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 3. GET — список файлов задачи
    // ═══════════════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<AttachmentResponse> getTaskAttachments(UUID taskId) {
        return attachmentMapper.toResponseList(
                attachmentRepository.findByTaskId(taskId));
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> getTaskAttachmentsByType(UUID taskId, AttachmentType type) {
        return attachmentMapper.toResponseList(
                attachmentRepository.findByTaskIdAndAttachmentType(taskId, type));
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 4. DOWNLOAD — стриминг файла напрямую
    // ═══════════════════════════════════════════════════════════════════════

    public InputStream downloadFile(UUID attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new AttachmentNotFoundException(attachmentId));
        try {
            return minioClient.getObject(bucket, attachment.getStoragePath());
        } catch (Exception e) {
            log.error("download failed: attachmentId={}", attachmentId, e);
            throw new MinioOperationException("Не удалось скачать файл", e);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 5. PRESIGNED URL — временная ссылка на скачивание (без стриминга)
    // ═══════════════════════════════════════════════════════════════════════

    public PresignedUrlResponse getPresignedUrl(UUID attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new AttachmentNotFoundException(attachmentId));
        try {
            String url = minioClient.getPresignedUrl(
                    bucket, attachment.getStoragePath(), presignedUrlExpirySeconds);
            return new PresignedUrlResponse(url, presignedUrlExpirySeconds);
        } catch (Exception e) {
            log.error("presignedUrl failed: attachmentId={}", attachmentId, e);
            throw new MinioOperationException("Не удалось создать ссылку на файл", e);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // 6. DELETE — удаление файла из MinIO + БД
    // ═══════════════════════════════════════════════════════════════════════

    @Transactional
    public void deleteAttachment(UUID attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new AttachmentNotFoundException(attachmentId));
        try {
            minioClient.deleteObject(bucket, attachment.getStoragePath());
            attachmentRepository.delete(attachment);
            log.info("Attachment deleted: id={} path={}", attachmentId, attachment.getStoragePath());
        } catch (Exception e) {
            log.error("deleteAttachment failed: attachmentId={}", attachmentId, e);
            throw new MinioOperationException("Не удалось удалить файл", e);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PRIVATE HELPERS
    // ═══════════════════════════════════════════════════════════════════════

    private void validateContentType(String contentType) {
        if (contentType == null || !allowedContentTypes.contains(contentType)) {
            throw new IllegalArgumentException(
                    "Недопустимый тип файла: " + contentType +
                            ". Разрешены: " + String.join(", ", allowedContentTypes));
        }
    }

    private void validateSimpleFileSize(long size) {
        long maxBytes = maxSimpleSizeMb * 1024 * 1024;
        if (size > maxBytes) {
            throw new IllegalArgumentException(
                    "Для файлов > " + maxSimpleSizeMb + "MB используйте multipart upload");
        }
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Недопустимое имя файла");
        }
        String safe = Paths.get(fileName).getFileName().toString();
        if (safe.isBlank()) {
            throw new IllegalArgumentException("Недопустимое имя файла");
        }
        return safe;
    }

    private String buildFilePath(UUID taskId, String fileId, String fileName) {
        return "tasks/" + taskId + "/" + fileId + "-" + fileName;
    }

    private String getSessionValue(UUID taskId, String fileId, String keyPrefix) {
        String value = redisTemplate.opsForValue().get(keyPrefix + fileId);
        if (value == null) {
            throw new UploadSessionExpiredException(taskId, fileId);
        }
        return value;
    }

    private void validateSessionOwner(UUID taskId, String fileId) {
        String storedTaskId = redisTemplate.opsForValue().get(TASK_ID_KEY + fileId);
        if (storedTaskId == null || !taskId.toString().equals(storedTaskId)) {
            throw new UploadSessionExpiredException(taskId, fileId);
        }
    }

    private void setWithTtl(String key, String value) {
        redisTemplate.opsForValue().set(key, value, SESSION_TTL_HOURS, TimeUnit.HOURS);
    }

    private Part[] buildParts(String fileId) {
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(PARTS_KEY + fileId);
        List<Part> parts = new ArrayList<>();
        entries.forEach((k, v) ->
                parts.add(new Part(Integer.parseInt(k.toString()), v.toString())));
        parts.sort(Comparator.comparingInt(Part::partNumber));
        return parts.toArray(new Part[0]);
    }

    private void abortUploadSilently(UUID taskId, String fileId, String filePath, String uploadId) {
        try {
            minioClient.abortUpload(bucket, filePath, uploadId);
            log.info("Multipart aborted in MinIO: taskId={} fileId={}", taskId, fileId);
        } catch (Exception ex) {
            log.warn("Failed to abort in MinIO: fileId={}", fileId, ex);
        }
    }

    private void cleanupSession(String fileId) {
        redisTemplate.delete(List.of(
                PARTS_KEY        + fileId,
                UPLOAD_ID_KEY    + fileId,
                PATH_KEY         + fileId,
                CONTENT_TYPE_KEY + fileId,
                FILE_NAME_KEY    + fileId,
                TOTAL_PARTS_KEY  + fileId,
                TASK_ID_KEY      + fileId
        ));
    }
}
