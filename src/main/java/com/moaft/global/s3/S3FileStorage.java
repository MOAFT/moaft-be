package com.moaft.global.s3;

import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;


import java.time.Duration;
import java.util.Optional;
@RequiredArgsConstructor
@Getter
@Component
@Slf4j
public class S3FileStorage {
    private final S3Presigner s3Presigner;
    private final S3Client s3Client;
    @Value("${aws.s3.put-expiration}")
    private Duration putExpiration;
    @Value("${aws.s3.get-expiration}")
    private Duration getExpiration;
    @Value("${aws.s3.bucket}")
    private String bucket;

    public String presignPut(String key, String mimeType) {
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(mimeType)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(putExpiration.toMinutes()))
                .putObjectRequest(putRequest)
                .build();

        return s3Presigner.presignPutObject(presignRequest).url().toString();
    }

    public String presignGet(String key) {
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(getExpiration.toMinutes()))
                .getObjectRequest(getRequest)
                .build();

        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    public boolean exists(String key) {
        return findSize(key).isPresent();
    }

    // S3에 올라온 파일의 실제 크기(바이트), 파일이 없으면 빈 값
    public Optional<Long> findSize(String key) {
        try {
            return Optional.of(
                    s3Client.headObject(request -> request.bucket(bucket).key(key)).contentLength()
            );
        } catch (SdkException e) {
            if (e instanceof S3Exception s3e && s3e.statusCode() == 404) {
                return Optional.empty();
            }
            log.error("S3 파일 확인 실패. key={}", key, e);
            throw new BusinessException(ErrorCode.MEDIA_STORAGE_ERROR);
        }
    }
}
