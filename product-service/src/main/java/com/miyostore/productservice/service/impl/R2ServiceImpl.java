package com.miyostore.productservice.service.impl;

import com.miyostore.productservice.dto.PresignedUrlResponse;
import com.miyostore.productservice.service.R2Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class R2ServiceImpl implements R2Service {

    private final S3Presigner s3Presigner;
    private final S3Client s3Client;

    @Value("${cloudflare.r2.bucket}")
    private String bucket;

    @Value("${cloudflare.r2.public-url}")
    private String publicUrl;

    @Override
    public PresignedUrlResponse generateUploadUrl(String fileName, String contentType) {
        String key = "products/" + UUID.randomUUID() + "/" + fileName;

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .putObjectRequest(putRequest)
                .signatureDuration(Duration.ofMinutes(10))
                .build();

        PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(presignRequest);

        String uploadUrl = presigned.url().toString();
        String imagePublicUrl = publicUrl + "/" + key;

        return new PresignedUrlResponse(uploadUrl, imagePublicUrl);
    }

    @Override
    public void deleteByPublicUrl(String imagePublicUrl) {
        if (imagePublicUrl == null || imagePublicUrl.isBlank()) return;

        // Extract key: everything after "<publicUrl>/"
        String prefix = publicUrl.endsWith("/") ? publicUrl : publicUrl + "/";
        if (!imagePublicUrl.startsWith(prefix)) {
            log.warn("Cannot delete R2 object — URL does not match configured public-url. url={}", imagePublicUrl);
            return;
        }
        String key = imagePublicUrl.substring(prefix.length());

        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build());
        log.info("Deleted R2 object: {}", key);
    }
}
