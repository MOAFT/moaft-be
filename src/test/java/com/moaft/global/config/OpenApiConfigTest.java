package com.moaft.global.config;

import com.moaft.domain.material.controller.MediaAssetController;
import com.moaft.domain.material.service.MediaAssetService;
import com.moaft.global.security.SecurityConfig;
import com.moaft.global.security.jwt.JwtProvider;
import com.moaft.global.security.oauth.CookieAuthorizationRequestRepository;
import com.moaft.global.security.oauth.OAuthLoginFailureHandler;
import com.moaft.global.security.oauth.OAuthLoginSuccessHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.configuration.SpringDocSecurityConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration;
import org.springdoc.webmvc.ui.SwaggerConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MediaAssetController.class)
@Import({SecurityConfig.class, OpenApiConfig.class})
@ImportAutoConfiguration({SpringDocConfiguration.class, SpringDocConfigProperties.class,
        SpringDocSecurityConfiguration.class, SpringDocWebMvcConfiguration.class,
        SwaggerConfig.class, SwaggerUiConfigProperties.class, SwaggerUiOAuthProperties.class})
@ActiveProfiles("test")
class OpenApiConfigTest {

    @Autowired MockMvc mvc;
    @MockitoBean MediaAssetService mediaAssetService;
    @MockitoBean JwtProvider jwtProvider;
    @MockitoBean ClientRegistrationRepository clientRegistrationRepository;
    @MockitoBean CookieAuthorizationRequestRepository cookieAuthorizationRequestRepository;
    @MockitoBean OAuthLoginSuccessHandler loginSuccessHandler;
    @MockitoBean OAuthLoginFailureHandler loginFailureHandler;

    @Test
    @DisplayName("Swagger UI는 로그인 없이 열린다")
    void swaggerUiIsPublic() throws Exception {
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("API 문서에 Bearer 인증과 snake_case 필드가 표시되고, 로그인 userId는 입력값으로 노출되지 않는다")
    void apiDocs() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.access_token.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].access_token").exists())
                .andExpect(jsonPath("$.paths['/media-assets/presigned-urls'].post.parameters").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.IssueUploadUrlRequestDto.properties.file_size").exists());
    }

    @Test
    @DisplayName("Swagger를 열어도 일반 API는 여전히 인증이 필요하다")
    void otherApisStillRequireLogin() throws Exception {
        mvc.perform(post("/media-assets/presigned-urls")).andExpect(status().isUnauthorized());
    }
}
