package com.moaft.global.security.oauth;

import com.moaft.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuthLoginFailureHandler implements AuthenticationFailureHandler {

    @Value("${app.fe-url}")
    private String feUrl;
    private final CookieAuthorizationRequestRepository cookieAuthorizationRequestRepository;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String provider = extractProvider(request.getRequestURI()); // /auth/kakao/callback → kakao
        ErrorCode errorCode = resolve(provider, exception);

        // 사용자에게는 코드만, 자세한 원인은 서버 로그에
        log.warn("OAuth 로그인 실패 provider={}, code={}, reason={}",
                provider, errorCode.getCode(), exception.getMessage(), exception);

        String target = UriComponentsBuilder.fromUriString(feUrl + "/login")
                .queryParam("error", errorCode.getCode())
                .build()
                .toUriString();
        cookieAuthorizationRequestRepository.deleteCookie(response);
        response.sendRedirect(target);
    }

    // 테스트에서 직접 부를 수 있게 package-private
    ErrorCode resolve(String provider, AuthenticationException exception) {
        if (!(exception instanceof OAuth2AuthenticationException oauthException)) {
            return ErrorCode.INTERNAL_SERVER_ERROR;
        }
        String error = oauthException.getError().getErrorCode();

        return switch (error) {
            case "authorization_request_not_found", "invalid_state_parameter" ->
                    ErrorCode.INVALID_OAUTH_STATE;
            case "access_denied" ->
                    byProvider(provider, ErrorCode.KAKAO_LOGIN_CANCELLED, ErrorCode.GOOGLE_LOGIN_CANCELLED);
            case "invalid_grant", "invalid_request" ->
                    byProvider(provider, ErrorCode.INVALID_KAKAO_AUTH_CODE, ErrorCode.INVALID_GOOGLE_AUTH_CODE);
            case "invalid_token_response" -> isServerError(exception)
                    ? byProvider(provider, ErrorCode.KAKAO_SERVER_ERROR, ErrorCode.GOOGLE_SERVER_ERROR)
                    : byProvider(provider, ErrorCode.INVALID_KAKAO_AUTH_CODE, ErrorCode.INVALID_GOOGLE_AUTH_CODE);
            case "invalid_token", "invalid_user_info_response" -> isServerError(exception)
                    ? byProvider(provider, ErrorCode.KAKAO_SERVER_ERROR, ErrorCode.GOOGLE_SERVER_ERROR)
                    : byProvider(provider, ErrorCode.INVALID_KAKAO_TOKEN, ErrorCode.INVALID_GOOGLE_TOKEN);
            default -> ErrorCode.INTERNAL_SERVER_ERROR;
        };
    }

    // 원인을 끝까지 따라가서 카카오/구글 서버 장애(5xx, 타임아웃)인지 확인
    private boolean isServerError(Throwable exception) {
        for (Throwable t = exception; t != null; t = t.getCause()) {
            if (t instanceof HttpServerErrorException || t instanceof ResourceAccessException) {
                return true;
            }
        }
        return false;
    }

    private ErrorCode byProvider(String provider, ErrorCode kakao, ErrorCode google) {
        return "google".equals(provider) ? google : kakao;
    }

    private String extractProvider(String uri) {
        String[] parts = uri.split("/"); // ["", "auth", "kakao", "callback"]
        return parts.length > 2 ? parts[2] : "";
    }


}