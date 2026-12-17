package com.restart.api.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger(springdoc) 설정. 인증이 필요한 API에는 컨트롤러에서 {@code @SecurityRequirement(name =
 * SwaggerConfig.BEARER_AUTH)}를 붙인다.
 */
@Configuration(proxyBeanMethods = false)
public class SwaggerConfig {

  public static final String BEARER_AUTH = "bearerAuth";

  @Bean
  public OpenAPI openAPI() {
    return new OpenAPI()
        .info(
            new Info().title("Restart API").description("소상공인 폐업 통합 관리 플랫폼 리스타트 API").version("v1"))
        .components(
            new Components()
                .addSecuritySchemes(
                    BEARER_AUTH,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
  }
}
