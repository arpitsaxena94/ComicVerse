package com.comicverse.store.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import jakarta.annotation.PreDestroy;
import java.net.URI;

@Service
public class NeonObjectStorageService {
    @Value("${AWS_ENDPOINT_URL_S3:}") private String endpoint;
    @Value("${AWS_REGION:}") private String region;
    @Value("${AWS_ACCESS_KEY_ID:}") private String accessKey;
    @Value("${AWS_SECRET_ACCESS_KEY:}") private String secretKey;
    @Value("${NEON_STORAGE_BUCKET:comicverse-files}") private String bucket;
    private S3Client client;

    private synchronized S3Client client() {
        if (client == null) {
            if (endpoint.isBlank() || region.isBlank() || accessKey.isBlank() || secretKey.isBlank()) {
                throw new IllegalStateException("Neon Object Storage is not configured");
            }
            client = S3Client.builder().region(Region.of(region)).endpointOverride(URI.create(endpoint))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build()).build();
        }
        return client;
    }

    public boolean enabled() {
        return !endpoint.isBlank() && !region.isBlank() && !accessKey.isBlank() && !secretKey.isBlank();
    }

    public void upload(String key, MultipartFile file, String contentType) throws Exception {
        client().putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
            software.amazon.awssdk.core.sync.RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
    }

    public ResponseInputStream<GetObjectResponse> download(String key) {
        return client().getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
    }

    @PreDestroy public void close() { if (client != null) client.close(); }
}
