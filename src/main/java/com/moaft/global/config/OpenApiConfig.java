package com.moaft.global.config;

import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;

@Configuration
public class OpenApiConfig {

    private static final String ACCESS_TOKEN = "access_token";

    // Authorize 버튼에 access token을 넣으면 모든 요청에 Authorization: Bearer 헤더가 붙는다
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("MOAFT API").version("v1"))
                .addSecurityItem(new SecurityRequirement().addList(ACCESS_TOKEN))
                .components(new Components().addSecuritySchemes(ACCESS_TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }

    // springdoc은 spring.jackson 설정을 따르지 않아 문서의 필드명도 실제 API처럼 snake_case로 맞춘다
    @Bean
    public ModelResolver modelResolver(ObjectMapperProvider objectMapperProvider,
                                       SpringDocConfigProperties springDocConfigProperties) {
        ObjectMapper objectMapper = objectMapperProvider.jsonMapper().rebuild()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        return new ModelResolver(objectMapper).openapi31(springDocConfigProperties.isOpenapi31());
    }
}
