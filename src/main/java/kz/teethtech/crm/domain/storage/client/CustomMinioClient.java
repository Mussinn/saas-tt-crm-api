package kz.teethtech.crm.domain.storage.client;

import io.minio.*;
import io.minio.http.Method;
import io.minio.messages.Part;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

@Slf4j
public class CustomMinioClient extends MinioAsyncClient {

    private final MinioClient minioClient;

    public CustomMinioClient(MinioClient minioClient, MinioAsyncClient asyncClient) {
        super(asyncClient);
        this.minioClient = minioClient;
    }

    public void putObject(String bucket, String path, InputStream is,
                          long size, String contentType) throws Exception {
        minioClient.putObject(
                PutObjectArgs.builder()
                        .bucket(bucket)
                        .object(path)
                        .stream(is, size, -1)
                        .contentType(contentType)
                        .build()
        );
    }

    public String initMultipartUpload(String bucket, String path, String contentType) throws Exception {
        CreateMultipartUploadResponse response =
                createMultipartUploadAsync(bucket, null, path, null, null).get();
        return response.result().uploadId();
    }

    public String uploadPart(String bucket, String path, InputStream is,
                             long size, String uploadId, int partNumber) throws Exception {
        UploadPartResponse response =
                uploadPartAsync(bucket, null, path, is, size, uploadId, partNumber, null, null).get();
        return response.etag();
    }

    public void completeUpload(String bucket, String path, String uploadId, Part[] parts) throws Exception {
        completeMultipartUploadAsync(bucket, null, path, uploadId, parts, null, null).get();
    }

    public void abortUpload(String bucket, String path, String uploadId) throws Exception {
        abortMultipartUploadAsync(bucket, null, path, uploadId, null, null).get();
    }

    public InputStream getObject(String bucket, String path) throws Exception {
        return minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(path)
                        .build()
        );
    }

    public String getPresignedUrl(String bucket, String path, int expirySeconds) throws Exception {
        return minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                        .bucket(bucket)
                        .object(path)
                        .expiry(expirySeconds, TimeUnit.SECONDS)
                        .method(Method.GET)
                        .build()
        );
    }

    public void deleteObject(String bucket, String path) throws Exception {
        minioClient.removeObject(
                RemoveObjectArgs.builder()
                        .bucket(bucket)
                        .object(path)
                        .build()
        );
    }

    public long getObjectSize(String bucket, String path) throws Exception {
        return minioClient.statObject(
                StatObjectArgs.builder()
                        .bucket(bucket)
                        .object(path)
                        .build()
        ).size();
    }
}