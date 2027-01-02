package com.moaft.global.s3;

import com.moaft.domain.material.enums.MimeType;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.util.UriComponentsBuilder;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// URL 서명은 S3에 접속하지 않으므로 가짜 키로 검증하고, S3를 호출하는 메서드는 S3Client를 mock으로 바꾼다
class S3FileStorageTest {

    private static final String KEY = "uploads/1/file.mp4";
    private static final String BASE_URL = "https://moaft-test.s3.ap-northeast-2.amazonaws.com/";

    private final S3Client s3Client = mock(S3Client.class);
    private S3Presigner s3Presigner;
    private S3FileStorage s3FileStorage;

    @BeforeEach
    void setUp() {
        s3Presigner = S3Presigner.builder()
                .region(Region.AP_NORTHEAST_2)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("test-access-key", "test-secret-key")))
                .build();
        s3FileStorage = new S3FileStorage(s3Presigner, s3Client);
        ReflectionTestUtils.setField(s3FileStorage, "bucket", "moaft-test");
        ReflectionTestUtils.setField(s3FileStorage, "putExpiration", Duration.ofMinutes(10));
        ReflectionTestUtils.setField(s3FileStorage, "getExpiration", Duration.ofHours(1));
    }

    @AfterEach
    void tearDown() {
        s3Presigner.close();
    }

    @Test
    @DisplayName("원본 업로드 URL은 10분 유효하고 크기·형식·덮어쓰기 금지 조건이 서명에 포함된다")
    void presignPut() {
        String url = s3FileStorage.presignPut(KEY, MimeType.MP4, 1000L);

        assertThat(url).startsWith(BASE_URL + KEY);
        assertThat(queryParam(url, "X-Amz-Expires")).isEqualTo("600");
        assertThat(signedHeaders(url)).contains("content-length", "content-type", "if-none-match");
    }

    @Test
    @DisplayName("크기를 모르는 썸네일은 크기 조건 없이 서명한다")
    void presignPutWithoutFileSize() {
        String url = s3FileStorage.presignPut("thumbnails/1/file.jpg", MimeType.JPEG, null);

        assertThat(signedHeaders(url))
                .contains("content-type", "if-none-match")
                .doesNotContain("content-length");
    }

    @Test
    @DisplayName("조회 URL은 1시간 동안 유효하다")
    void presignGet() {
        String url = s3FileStorage.presignGet(KEY);

        assertThat(url).startsWith(BASE_URL + KEY);
        assertThat(queryParam(url, "X-Amz-Expires")).isEqualTo("3600");
    }

    @Test
    @DisplayName("파일이 있으면 실제 크기를 반환한다")
    void findSize() {
        when(s3Client.headObject(headRequest()))
                .thenReturn(HeadObjectResponse.builder().contentLength(2000L).build());

        assertThat(s3FileStorage.findSize(KEY)).contains(2000L);
    }

    @Test
    @DisplayName("파일이 없으면(404) 빈 값을 반환한다")
    void findSizeNotFound() {
        when(s3Client.headObject(headRequest())).thenThrow(S3Exception.builder().statusCode(404).build());

        assertThat(s3FileStorage.findSize(KEY)).isEmpty();
    }

    @Test
    @DisplayName("권한 오류(403)나 연결 실패는 파일 없음이 아니라 MEDIA_STORAGE_ERROR")
    void findSizeStorageError() {
        when(s3Client.headObject(headRequest()))
                .thenThrow(S3Exception.builder().statusCode(403).build())
                .thenThrow(SdkClientException.create("연결 실패"));

        assertStorageError(() -> s3FileStorage.findSize(KEY));
        assertStorageError(() -> s3FileStorage.findSize(KEY));
    }

    @Test
    @DisplayName("삭제에 실패하면 MEDIA_STORAGE_ERROR")
    void deleteStorageError() {
        when(s3Client.deleteObject(deleteRequest())).thenThrow(SdkClientException.create("연결 실패"));

        assertStorageError(() -> s3FileStorage.delete(KEY));
    }

    private static Consumer<HeadObjectRequest.Builder> headRequest() {
        return any();
    }

    private static Consumer<DeleteObjectRequest.Builder> deleteRequest() {
        return any();
    }

    private static String queryParam(String url, String name) {
        String value = UriComponentsBuilder.fromUriString(url).build().getQueryParams().getFirst(name);
        return value == null ? null : URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    // X-Amz-SignedHeaders=content-type;host;... → 업로드할 때 반드시 같은 값을 보내야 하는 헤더 목록
    private static List<String> signedHeaders(String url) {
        return List.of(queryParam(url, "X-Amz-SignedHeaders").split(";"));
    }

    private static void assertStorageError(ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.MEDIA_STORAGE_ERROR);
    }
}
