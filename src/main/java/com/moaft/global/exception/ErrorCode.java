package com.moaft.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "서버 내부 오류입니다."),
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "잘못된 입력입니다."),

    // Auth - 토큰
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "EXPIRED_TOKEN", "만료된 토큰입니다."),
    REFRESH_TOKEN_NOT_FOUND(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_NOT_FOUND", "로그인이 필요합니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "INVALID_REFRESH_TOKEN 않은 리프레시 토큰입니다."),
    EXPIRED_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "EXPIRED_REFRESH_TOKEN","로그인이 만료되었습니다."),
    // 공통

    // Auth - 소셜 로그인
    INVALID_OAUTH_STATE(HttpStatus.BAD_REQUEST, "INVALID_OAUTH_STATE", "유효하지 않은 로그인 요청입니다."),
    KAKAO_LOGIN_CANCELLED(HttpStatus.BAD_REQUEST, "KAKAO_LOGIN_CANCELLED", "카카오 로그인이 취소되었습니다."),
    INVALID_KAKAO_AUTH_CODE(HttpStatus.BAD_REQUEST,"INVALID_KAKAO_AUTH_CODE", "유효하지 않은 카카오 인가 코드입니다."),
    INVALID_KAKAO_TOKEN(HttpStatus.UNAUTHORIZED, "INVALID_KAKAO_TOKEN", "유효하지 않은 카카오 토큰입니다."),
    KAKAO_SERVER_ERROR(HttpStatus.BAD_GATEWAY, "KAKAO_SERVER_ERROR", "카카오 서버와 통신에 실패했습니다."),
    GOOGLE_LOGIN_CANCELLED(HttpStatus.BAD_REQUEST, "GOOGLE_LOGIN_CANCELLED", "구글 로그인이 취소되었습니다."),
    INVALID_GOOGLE_AUTH_CODE(HttpStatus.BAD_REQUEST, "INVALID_GOOGLE_AUTH_CODE", "유효하지 않은 구글 인가 코드입니다."),
    INVALID_GOOGLE_TOKEN(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN", "유효하지 않은 구글 토큰입니다."),
    GOOGLE_SERVER_ERROR(HttpStatus.BAD_GATEWAY, "GOOGLE_SERVER_ERROR", "구글 서버와 통신에 실패했습니다."),

    // Auth - 회원가입
    INVALID_SIGNUP_TOKEN(HttpStatus.UNAUTHORIZED, "INVALID_SIGNUP_TOKEN", "회원가입 정보가 유효하지 않습니다. 다시 로그인해 주세요."),
    ALREADY_SIGNED_UP(HttpStatus.CONFLICT, "ALREADY_SIGNED_UP", "이미 가입된 계정입니다."),
    REQUIRED_POLICY_NOT_AGREED(HttpStatus.BAD_REQUEST, "REQUIRED_POLICY_NOT_AGREED", "필수 약관에 동의해 주세요."),

    // 회원
    DUPLICATE_USERNAME(HttpStatus.CONFLICT, "DUPLICATE_USERNAME", "이미 사용 중인 아이디입니다."),
    // Record
    RECORD_ACCESS_DENIED(HttpStatus.FORBIDDEN, "RECORD_ACCESS_DENIED", "접근할 수 없는 기록입니다."),

    // AI
    AI_ANALYSIS_FAILED(HttpStatus.BAD_GATEWAY, "AI_ANALYSIS_FAILED", "AI 분석 결과를 가져오지 못했습니다."),
    AI_ANALYSIS_JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "AI_ANALYSIS_JOB_NOT_FOUND", "AI 분석 작업을 찾을 수 없습니다."),
    AI_ANALYSIS_RESULT_UNAVAILABLE(HttpStatus.CONFLICT, "AI_ANALYSIS_RESULT_UNAVAILABLE", "AI 분석 결과를 조회할 수 없는 상태입니다."),
    AI_ANALYSIS_ALREADY_RUNNING(HttpStatus.CONFLICT, "AI_ANALYSIS_ALREADY_RUNNING", "분석 작업이 이미 진행 중입니다."),
    AI_ANALYSIS_RETRY_UNAVAILABLE(HttpStatus.CONFLICT, "AI_ANALYSIS_RETRY_UNAVAILABLE", "재시도할 수 없는 분석 작업입니다."),
    // 회원 및 인증인가 관련
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "유효하지 않은 토큰입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "회원을 찾을 수 없습니다"),
    // 기록 관련
    RECORD_NOT_FOUND(HttpStatus.NOT_FOUND, "RECORD_NOT_FOUND", "기록을 찾을 수 없습니다."),
    // 미디어 파일 관련
    MEDIA_ASSET_NOT_FOUND(HttpStatus.NOT_FOUND, "MEDIA_ASSET_NOT_FOUND", "해당 미디어 파일을 찾을 수 없습니다."),
    MEDIA_ASSET_NOT_UPLOADED(HttpStatus.BAD_REQUEST, "MEDIA_ASSET_NOT_UPLOADED", "해당 미디어 파일이 아직 업로드되지 않았습니다."),
    MEDIA_ASSET_ACCESS_DENIED(HttpStatus.FORBIDDEN, "MEDIA_ASSET_ACCESS_DENIED", "해당 미디어 파일에 접근할 수 없습니다."),
    MEDIA_ASSET_SIZE_EXCEEDED(HttpStatus.CONTENT_TOO_LARGE, "MEDIA_ASSET_SIZE_EXCEEDED", "파일 용량 초과입니다."),
    MEDIA_ASSET_UNSUPPORTED_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "MEDIA_ASSET_UNSUPPORTED_TYPE", "지원하지 않는 파일 형식입니다."),
    MEDIA_STORAGE_ERROR(HttpStatus.BAD_GATEWAY, "MEDIA_STORAGE_ERROR", "파일 저장소에 연결하지 못했습니다. 잠시 후 다시 시도해 주세요."),
    MEDIA_ASSET_IN_USE(HttpStatus.CONFLICT, "MEDIA_ASSET_IN_USE", "사용 중인 파일은 삭제할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
