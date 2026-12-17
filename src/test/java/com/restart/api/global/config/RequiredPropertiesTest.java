package com.restart.api.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

class RequiredPropertiesTest {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withInitializer(new ConfigDataApplicationContextInitializer())
          .withConfiguration(
              AutoConfigurations.of(
                  ValidationAutoConfiguration.class, DataRedisAutoConfiguration.class))
          .withUserConfiguration(CorsPropertiesConfig.class)
          // 테스트 공용 값(classpath:/config/)을 읽으면 필수 값 누락을 검증할 수 없다
          .withSystemProperties(
              "spring.profiles.active=prod", "spring.config.location=classpath:/");

  @Test
  @DisplayName("prod에서 필수 값이 모두 있으면 기동한다")
  void startup_allRequiredValues_succeeds() {
    contextRunner
        .withSystemProperties("REDIS_HOST=redis", "CORS_ALLOWED_ORIGINS=https://a.kr,https://b.kr")
        .run(context -> {
          assertThat(context).hasNotFailed();
          assertThat(context.getBean(CorsProperties.class).allowedOrigins())
              .containsExactly("https://a.kr", "https://b.kr");
        });
  }

  @Test
  @DisplayName("prod에서 REDIS_HOST가 없으면 기동에 실패한다")
  void startup_missingRedisHost_fails() {
    contextRunner
        .withSystemProperties("CORS_ALLOWED_ORIGINS=https://a.kr")
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("'host' must not be empty"));
  }

  @Test
  @DisplayName("prod에서 CORS_ALLOWED_ORIGINS가 없으면 기동에 실패한다")
  void startup_missingCorsOrigins_fails() {
    contextRunner
        .withSystemProperties("REDIS_HOST=redis")
        .run(context ->
            assertThat(context).getFailure().rootCause().hasMessageContaining("allowedOrigins"));
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(CorsProperties.class)
  static class CorsPropertiesConfig {}
}
