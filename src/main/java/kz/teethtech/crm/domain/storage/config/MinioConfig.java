package kz.teethtech.crm.domain.storage.config;

import io.minio.MinioAsyncClient;
import io.minio.MinioClient;
import kz.teethtech.crm.domain.storage.client.CustomMinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    @Value("${minio.url}")
    private String url;

    @Value("${minio.access-key}")
    private String accessKey;

    @Value("${minio.secret-key}")
    private String secretKey;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey, secretKey)
                .build();
    }

    /**
     * CustomMinioClient наследуется от MinioAsyncClient — регистрируем его как бин.
     * Отдельный MinioAsyncClient бин не нужен.
     */
    @Bean
    public CustomMinioClient customMinioClient(MinioClient minioClient) {
        MinioAsyncClient asyncClient = MinioAsyncClient.builder()
                .endpoint(url)
                .credentials(accessKey, secretKey)
                .build();
        return new CustomMinioClient(minioClient, asyncClient);
    }
}