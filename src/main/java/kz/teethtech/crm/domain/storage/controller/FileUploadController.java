package kz.teethtech.crm.domain.storage.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.teethtech.crm.domain.storage.dto.*;
import kz.teethtech.crm.domain.storage.enums.AttachmentType;
import kz.teethtech.crm.domain.storage.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("tasks")
@RequiredArgsConstructor
@Tag(name = "7. Управление Файлами и Хранилищем", description = "Загрузка 3D-моделей (STL/OBJ), снимков КТ и документов к производственным задачам")
@SecurityRequirement(name = "Bearer Authentication")
public class FileUploadController {

    private final FileUploadService fileUploadService;

    @PostMapping(value = "/{taskId}/files/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Простая загрузка файла (до 10MB)",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Подходит для быстрых вложений: обычных фотографий наряда, текстовых документов, чеков или картинок-комментариев."
    )
    public ResponseEntity<AttachmentResponse> simpleUpload(
            @PathVariable UUID taskId,
            @RequestParam MultipartFile file,
            @RequestParam(defaultValue = "FILE") AttachmentType type
    ) {
        return ResponseEntity.ok(fileUploadService.simpleUpload(taskId, file, type));
    }

    @PostMapping("/{taskId}/files/multipart/init")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Инициализация чанковой (multipart) загрузки (от 10MB)",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Первый шаг для загрузки больших файлов (3D-сканы, тяжелые STL/OBJ модели, архивы КТ). Возвращает `fileId` сессии."
    )
    public ResponseEntity<InitUploadResponse> initMultipart(
            @PathVariable UUID taskId,
            @RequestParam String fileName,
            @RequestParam String contentType,
            @RequestParam int totalParts
    ) {
        return ResponseEntity.ok(
                fileUploadService.initMultipartUpload(taskId, fileName, contentType, totalParts));
    }

    @PostMapping(value = "/{taskId}/files/multipart/{fileId}/part", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Загрузка отдельной части (чанка) файла",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Последовательная или параллельная отправка блоков большого файла. Номер части (`partNumber`) начинается с 1."
    )
    public ResponseEntity<Void> uploadPart(
            @PathVariable UUID taskId,
            @PathVariable String fileId,
            @RequestParam int partNumber,
            @RequestParam MultipartFile file
    ) {
        fileUploadService.uploadPart(taskId, fileId, partNumber, file);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{taskId}/files/multipart/{fileId}/complete")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Завершить чанковую загрузку",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Сигнализирует серверу, что все части успешно переданы. Сервер собирает их воедино в облачном хранилище/S3 и создает финальный `Attachment`."
    )
    public ResponseEntity<AttachmentResponse> completeMultipart(
            @PathVariable UUID taskId,
            @PathVariable String fileId
    ) {
        return ResponseEntity.ok(fileUploadService.completeMultipartUpload(taskId, fileId));
    }

    @GetMapping("/{taskId}/files/multipart/{fileId}/progress")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Проверить статус/прогресс загрузки",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Возвращает информацию о том, какие чанки уже долетели до сервера. Полезно для восстановления загрузки при обрыве связи."
    )
    public ResponseEntity<UploadProgressResponse> getProgress(
            @PathVariable UUID taskId,
            @PathVariable String fileId
    ) {
        return ResponseEntity.ok(fileUploadService.getProgress(taskId, fileId));
    }

    @DeleteMapping("/{taskId}/files/multipart/{fileId}/abort")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Отменить/прервать чанковую загрузку",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Прерывает сессию загрузки и мгновенно очищает все уже загруженные временные буферные куски файла с сервера."
    )
    public ResponseEntity<Void> abortMultipart(
            @PathVariable UUID taskId,
            @PathVariable String fileId
    ) {
        fileUploadService.abortMultipartUpload(taskId, fileId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}/files")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Список прикрепленных файлов к задаче",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Возвращает метаданные всех файлов, привязанных к текущему технологическому этапу. Доступна фильтрация по типу контента."
    )
    public ResponseEntity<List<AttachmentResponse>> getFiles(
            @PathVariable UUID taskId,
            @Parameter(description = "Фильтр по типу: CAD_MODEL, DICOM, LAB_PHOTO и т.д.")
            @RequestParam(required = false) AttachmentType type
    ) {
        if (type != null) {
            return ResponseEntity.ok(fileUploadService.getTaskAttachmentsByType(taskId, type));
        }
        return ResponseEntity.ok(fileUploadService.getTaskAttachments(taskId));
    }

    @GetMapping("/{taskId}/files/{attachmentId}/download")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Скачать файл напрямую через стрим",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Потоковое скачивание контента напрямую через бэкенд. Рекомендуется для небольших файлов."
    )
    public ResponseEntity<InputStreamResource> download(
            @PathVariable UUID taskId,
            @PathVariable UUID attachmentId
    ) {
        InputStream is = fileUploadService.downloadFile(attachmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + attachmentId + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(is));
    }

    @GetMapping("/{taskId}/files/{attachmentId}/url")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Сгенерировать временную presigned-ссылку",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Возвращает подписанный URL (например, AWS S3 / MinIO presigned URL) для прямого и быстрого скачивания файла клиентом в обход основного сервера."
    )
    public ResponseEntity<PresignedUrlResponse> getPresignedUrl(
            @PathVariable UUID taskId,
            @PathVariable UUID attachmentId
    ) {
        return ResponseEntity.ok(fileUploadService.getPresignedUrl(attachmentId));
    }

    @DeleteMapping("/{taskId}/files/{attachmentId}")
    @PreAuthorize("@taskAccessGuard.canAccess(#taskId, authentication)")
    @Operation(
            summary = "Удалить вложение",
            description = "🔒 **Доступ: Администратор или Исполнитель задачи** \n\n" +
                    "Физически удаляет файл из файлового хранилища/облака и стирает запись об `Attachment` из СУБД."
    )
    public ResponseEntity<Void> deleteFile(
            @PathVariable UUID taskId,
            @PathVariable UUID attachmentId
    ) {
        fileUploadService.deleteAttachment(attachmentId);
        return ResponseEntity.noContent().build();
    }
}