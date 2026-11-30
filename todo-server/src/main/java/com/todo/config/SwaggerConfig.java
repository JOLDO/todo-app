package com.todo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Swagger 우측 상단 Authorize에 access token 넣으면 모든 요청에 Bearer 헤더 붙음
@Configuration
public class SwaggerConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("Todo API").description("할일 + AI 챗봇").version("v1"))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()    // 오른쪽 위 Authorize 버튼을 만듦
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                //Authorize에 토큰을 넣으면 모든 요청에 Authorization: Bearer 토큰 헤더를 붙임
                //모든 요청에 붙이지 않으려면 .addSecurityItem을 빼고 인증 필요한 API마다 @SecurityRequirement(name = "bearerAuth")를 붙여줘야 함
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
