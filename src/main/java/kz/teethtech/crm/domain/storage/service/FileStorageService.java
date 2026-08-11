//package kz.teethtech.crm.domain.storage.service;
//
//import io.minio.*;
//import kz.teethtech.crm.domain.storage.entity.Attachment;
//import kz.teethtech.crm.domain.storage.exception.*;
//import kz.teethtech.crm.domain.storage.repository.AttachmentRepository;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.data.redis.core.StringRedisTemplate;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//import org.springframework.web.multipart.MultipartFile;
//
//import jakarta.annotation.PostConstruct;
//
//import java.io.*;
//import java.nio.charset.StandardCharsets;
//import java.util.Base64;
//import java.util.List;
//import java.util.UUID;
//import java.util.concurrent.TimeUnit;
//
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class FileStorageService {
//
//    private final MinioClient minioClient;
//    private final AttachmentRepository attachmentRepository;
//    private final StringRedisTemplate redisTemplate;
//
//    @Value("${minio.bucket-name}")
//    private String bucketName;
//    private static final long MAX_FILE_SIZE = 100 * 1024 * 1024; // 100MB
//
//    private static final String PREFIX = "upload:task:";
//
//    @PostConstruct
//    public void init() {
//        try {
//            boolean exists = minioClient.bucketExists(
//                    BucketExistsArgs.builder().bucket(bucketName).build()
//            );
//
//            if (!exists) {
//                minioClient.makeBucket(
//                        MakeBucketArgs.builder().bucket(bucketName).build()
//                );
//            }
//        } catch (Exception e) {
//            throw new RuntimeException("MinIO init failed", e);
//        }
//    }
//
//    public void initUpload(UUID taskId, String fileId) {
//        String key = key(taskId, fileId);
//        redisTemplate.delete(key);
//        redisTemplate.expire(key, 30, TimeUnit.MINUTES);
//    }
//
//    public void saveChunk(UUID taskId, String fileId, int chunkIndex, int totalChunks, MultipartFile chunk) {
//
//        String key = key(taskId, fileId);
//
//        try {
//            byte[] bytes = chunk.getBytes();
//            String encoded = Base64.getEncoder().encodeToString(bytes);
//
//            // LIST PUSH (safe)
//            redisTemplate.opsForList().rightPush(key, encoded);
//
//            redisTemplate.expire(key, 30, TimeUnit.MINUTES);
//
//            if (chunkIndex == totalChunks - 1) {
//                completeUpload(taskId, fileId, chunk.getOriginalFilename(), chunk.getContentType());
//            }
//
//        } catch (Exception e) {
//            throw new RuntimeException("Chunk upload failed", e);
//        }
//    }
//
//    public int getUploadedChunksCount(UUID taskId, String fileId) {
//        String key = key(taskId, fileId);
//
//        Long size = redisTemplate.opsForList().size(key);
//        return size != null ? size.intValue() : 0;
//    }
//
//    @Transactional
//    public void completeUpload(UUID taskId, String fileId, String fileName, String contentType) {
//
//        String key = key(taskId, fileId);
//
//        List<String> chunks = redisTemplate.opsForList().range(key, 0, -1);
//
//        if (chunks == null || chunks.isEmpty()) {
//            throw new UploadSessionExpiredException(taskId, key);
//        }
//
//        try {
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//
//            for (String chunk : chunks) {
//                byte[] decoded = Base64.getDecoder().decode(chunk);
//                baos.write(decoded);
//            }
//
//            byte[] fileBytes = baos.toByteArray();
//
//            String ext = "";
//            if (fileName != null && fileName.contains(".")) {
//                ext = fileName.substring(fileName.lastIndexOf("."));
//            }
//
//            String storagePath =
//                    "tasks/" + taskId + "/" + fileId + ext;
//
//            try (InputStream is = new ByteArrayInputStream(fileBytes)) {
//
//                minioClient.putObject(
//                        PutObjectArgs.builder()
//                                .bucket(bucketName)
//                                .object(storagePath)
//                                .stream(is, fileBytes.length, -1)
//                                .contentType(contentType)
//                                .build()
//                );
//            }
//
//            Attachment attachment = new Attachment();
//            attachment.setFileName(fileName);
//            attachment.setStoragePath(storagePath);
//            attachment.setContentType(contentType);
//            attachment.setFileSize((long) fileBytes.length);
//            attachment.setRelatedType("ORDER_TASK");
//            attachment.setRelatedId(taskId);
//
//            attachmentRepository.save(attachment);
//
//            redisTemplate.delete(key);
//
//        } catch (Exception e) {
//            throw new RuntimeException("File assembly failed", e);
//        }
//    }
//
//    private String key(UUID taskId, String fileId) {
//        return PREFIX + taskId + ":" + fileId + ":chunks";
//    }
//}