package com.conectavalle.backend.storage.config;

import io.minio.MinioClient;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    private static final Logger log =
            LoggerFactory.getLogger(MinioConfig.class);

    @Bean
    public MinioClient minioClient(
            @Value("${app.storage.minio.endpoint}")
            String endpoint,

            @Value("${app.storage.minio.access-key}")
            String accessKey,

            @Value("${app.storage.minio.secret-key}")
            String secretKey) {

        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }

    @Bean
    @ConditionalOnProperty(
            name = "app.storage.minio.verify-on-startup",
            havingValue = "true")
    public ApplicationRunner initializeMinio(
            MinioClient minioClient,

            @Value("${app.storage.minio.bucket}")
            String bucket) {

        return args -> {

            try {

                boolean exists = minioClient.bucketExists(
                        BucketExistsArgs.builder()
                                .bucket(bucket)
                                .build());

                if (!exists) {

                    minioClient.makeBucket(
                            MakeBucketArgs.builder()
                                    .bucket(bucket)
                                    .build());

                    log.info("MinIO bucket created: {}", bucket);

                } else {

                    log.info("MinIO bucket already exists: {}", bucket);
                }

                log.info("MinIO storage initialized successfully");

            } catch (Exception ex) {

                log.warn(
                        "No se pudo verificar o inicializar el bucket '{}' en MinIO al arrancar; "
                                + "la aplicación continuará sin almacenamiento disponible hasta que MinIO responda: {}",
                        bucket,
                        ex.getMessage());
            }
        };
    }
}
