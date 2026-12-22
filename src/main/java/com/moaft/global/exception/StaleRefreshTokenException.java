package com.moaft.global.exception;

// 응답 코드는 A004 그대로, 다른 요청이 넣은 새 쿠키가 브라우저에 있을 수 있기 때문에 쿠키를 지우지 않음
public class StaleRefreshTokenException extends BusinessException {
    public StaleRefreshTokenException() {
        super(ErrorCode.INVALID_REFRESH_TOKEN);
    }
}
