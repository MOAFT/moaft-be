package com.moaft.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "잘못된 입력입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C999", "서버 내부 오류입니다."),

    // Auth - 토큰
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "A001", "유효하지 않은 토큰입니다."),
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "A002", "만료된 토큰입니다."),
    REFRESH_TOKEN_NOT_FOUND(HttpStatus.UNAUTHORIZED, "A003", "로그인이 필요합니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "A004", "유효하지 않은 리프레시 토큰입니다."),
    EXPIRED_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "A005","로그인이 만료되었습니다."),

    // Auth - 소셜 로그인
    INVALID_OAUTH_STATE(HttpStatus.BAD_REQUEST, "A006", "유효하지 않은 로그인 요청입니다."),
    KAKAO_LOGIN_CANCELLED(HttpStatus.BAD_REQUEST, "A007", "카카오 로그인이 취소되었습니다."),
    INVALID_KAKAO_AUTH_CODE(HttpStatus.BAD_REQUEST,"A008", "유효하지 않은 카카오 인가 코드입니다."),
    INVALID_KAKAO_TOKEN(HttpStatus.UNAUTHORIZED, "A009", "유효하지 않은 카카오 토큰입니다."),
    KAKAO_SERVER_ERROR(HttpStatus.BAD_GATEWAY, "A010", "카카오 서버와 통신에 실패했습니다."),
    GOOGLE_LOGIN_CANCELLED(HttpStatus.BAD_REQUEST, "A011", "구글 로그인이 취소되었습니다."),
    INVALID_GOOGLE_AUTH_CODE(HttpStatus.BAD_REQUEST, "A012", "유효하지 않은 구글 인가 코드입니다."),
    INVALID_GOOGLE_TOKEN(HttpStatus.UNAUTHORIZED, "A013", "유효하지 않은 구글 토큰입니다."),
    GOOGLE_SERVER_ERROR(HttpStatus.BAD_GATEWAY, "A014", "구글 서버와 통신에 실패했습니다."),

    // Record
    RECORD_NOT_FOUND(HttpStatus.NOT_FOUND, "R001", "기록을 찾을 수 없습니다."),
    RECORD_ACCESS_DENIED(HttpStatus.FORBIDDEN, "R002", "접근할 수 없는 기록입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
