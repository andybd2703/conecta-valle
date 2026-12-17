package com.conectavalle.backend.storage.service;

import com.conectavalle.backend.storage.exception.StorageException;

import io.minio.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Service
public class ObjectStorageService {

    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private final MinioClient minioClient;
    private final String bucket;

    public ObjectStorageService(
            MinioClient minioClient,
            @Value("${app.storage.minio.bucket}") String bucket) {

        this.minioClient = minioClient;
        this.bucket = bucket;
    }

    public void upload(
            String objectKey,
            byte[] bytes,
            String contentType) {

        try (var input = new ByteArrayInputStream(bytes)) {

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectKey)
                            .stream(input, bytes.length, -1)
                            .contentType(contentType)
                            .build());

        } catch (Exception ex) {

            throw new StorageException(
                    "No fue posible almacenar la imagen.", ex);
        }
    }

    public byte[] download(String objectKey) {

        try (var response = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectKey)
                        .build())) {

            byte[] bytes = response.readNBytes(MAX_BYTES + 1);

            if (bytes.length == 0 || bytes.length > MAX_BYTES) {
                throw new IOException("Invalid stored object size");
            }

            return bytes;

        } catch (Exception ex) {

            throw new StorageException(
                    "No fue posible recuperar la imagen.", ex);
        }
    }

    public void delete(String objectKey) {

        try {

            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectKey)
                            .build());

        } catch (Exception ex) {

            throw new StorageException(
                    "No fue posible eliminar la imagen.", ex);
        }
    }
}
