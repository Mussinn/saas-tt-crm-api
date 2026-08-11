//package kz.teethtech.crm.domain.storage.controller;
//
//import kz.teethtech.crm.domain.storage.service.FileStorageService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.util.UUID;
//
//@RestController
//@RequestMapping("tasks")
//@RequiredArgsConstructor
//public class ChunkUploadController {
//
//    private final FileStorageService fileStorageService;
//
//        @PostMapping("/{taskId}/upload/init")
//    public ResponseEntity<String> initUpload(
//            @PathVariable UUID taskId,
//            @RequestParam String fileId
//    ) {
//        fileStorageService.initUpload(taskId, fileId);
//        return ResponseEntity.ok("Upload session created");
//    }
//
//    @PostMapping("/{taskId}/upload-chunk")
//    public ResponseEntity<String> uploadChunk(
//            @PathVariable UUID taskId,
//            @RequestParam("fileId") String fileId,
//            @RequestParam("chunkIndex") int chunkIndex,
//            @RequestParam("totalChunks") int totalChunks,
//            @RequestParam("file") MultipartFile chunk
//    ) {
//
//        fileStorageService.saveChunk(taskId, fileId, chunkIndex, totalChunks, chunk);
//        return ResponseEntity.ok("Chunk " + chunkIndex + " received");
//    }
//
//    @GetMapping("/{taskId}/upload/status")
//    public ResponseEntity<Integer> getStatus(
//            @PathVariable UUID taskId,
//            @RequestParam String fileId
//    ) {
//        return ResponseEntity.ok(
//                fileStorageService.getUploadedChunksCount(taskId, fileId)
//        );
//    }
//
//    @PostMapping("/{taskId}/upload/complete")
//    public ResponseEntity<String> completeUpload(
//            @PathVariable UUID taskId,
//            @RequestParam String fileId,
//            @RequestParam String fileName,
//            @RequestParam String contentType
//    ) {
//        fileStorageService.completeUpload(taskId, fileId, fileName, contentType);
//        return ResponseEntity.ok("File assembled and stored");
//    }
//}