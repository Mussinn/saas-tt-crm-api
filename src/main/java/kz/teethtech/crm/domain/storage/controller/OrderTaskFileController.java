//package kz.teethtech.crm.domain.storage.controller;
//
//import kz.teethtech.crm.domain.storage.entity.Attachment;
//import kz.teethtech.crm.domain.storage.service.FileStorageService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.MediaType;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.util.List;
//import java.util.UUID;
//
//@RestController
//@RequestMapping("/api/v1/tasks")
//@RequiredArgsConstructor
//public class OrderTaskFileController {
//
//    private final FileStorageService fileStorageService;
//
//    // Загрузить файл к задаче
//    @PostMapping(value = "/{taskId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    public ResponseEntity<Attachment> uploadFile(
//            @PathVariable UUID taskId,
//            @RequestParam("file") MultipartFile file) {
//        return ResponseEntity.ok(fileStorageService.uploadTaskFile(taskId, file));
//    }
//
//    // Получить список всех файлов задачи (с временными ссылками для скачивания/просмотра)
//    @GetMapping("/{taskId}/files")
//    public ResponseEntity<List<FileResponse>> getTaskFiles(@PathVariable UUID taskId) {
//        List<Attachment> attachments = fileStorageService.getFilesForTask(taskId);
//
//        List<FileResponse> response = attachments.stream().map(att -> new FileResponse(
//                att.getId(),
//                att.getFileName(),
//                att.getContentType(),
//                fileStorageService.getDownloadUrl(att.getId()) // Фронтенд получит готовую http://... ссылку на картинку
//        )).toList();
//
//        return ResponseEntity.ok(response);
//    }
//
//    public record FileResponse(UUID id, String name, String contentType, String url) {}
//}