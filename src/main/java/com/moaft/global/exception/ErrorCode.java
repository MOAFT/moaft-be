package com.moaft.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "잘못된 입력입니다."),

    // Auth
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "A001", "유효하지 않은 토큰입니다."),

    // Record
    RECORD_NOT_FOUND(HttpStatus.NOT_FOUND, "R001", "기록을 찾을 수 없습니다."),
    RECORD_ACCESS_DENIED(HttpStatus.FORBIDDEN, "R002", "접근할 수 없는 기록입니다."),

    // AI
    AI_ANALYSIS_FAILED(HttpStatus.BAD_GATEWAY, "AI001", "AI 분석 결과를 가져오지 못했습니다."),
    AI_ANALYSIS_JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "AI002", "AI 분석 작업을 찾을 수 없습니다."),
    AI_ANALYSIS_RESULT_UNAVAILABLE(HttpStatus.CONFLICT, "AI003", "AI 분석 결과를 조회할 수 없는 상태입니다."),
    AI_ANALYSIS_ALREADY_RUNNING(HttpStatus.CONFLICT, "AI004", "분석 작업이 이미 진행 중입니다."),
    AI_ANALYSIS_RETRY_UNAVAILABLE(HttpStatus.CONFLICT, "AI005", "재시도할 수 없는 분석 작업입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
