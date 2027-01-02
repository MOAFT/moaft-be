package com.moaft.global.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

@Schema(description = "경로 변수의 타입 변환에 실패했을 때 Spring Boot가 반환하는 기본 오류 응답")
public record PathVariableErrorResponse(
        OffsetDateTime timestamp,
        @Schema(example = "400") int status,
        @Schema(example = "Bad Request") String error,
        String path
) {
}
