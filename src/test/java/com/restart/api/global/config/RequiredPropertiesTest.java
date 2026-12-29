package com.restart.api.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.restart.api.global.security.JwtProperties;
import com.restart.api.infra.mail.MailAccountProperties;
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

  private static final String JWT_SECRET = "JWT_SECRET=" + "a".repeat(32);
  private static final String MAIL_USERNAME = "MAIL_USERNAME=restart@example.com";
  private static final String MAIL_PASSWORD = "MAIL_PASSWORD=password";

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
        .withSystemProperties(
            "REDIS_HOST=redis",
            "CORS_ALLOWED_ORIGINS=https://a.kr,https://b.kr",
            JWT_SECRET,
            MAIL_USERNAME,
            MAIL_PASSWORD)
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
        .withSystemProperties(
            "CORS_ALLOWED_ORIGINS=https://a.kr", JWT_SECRET, MAIL_USERNAME, MAIL_PASSWORD)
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
        .withSystemProperties("REDIS_HOST=redis", JWT_SECRET, MAIL_USERNAME, MAIL_PASSWORD)
        .run(context ->
            assertThat(context).getFailure().rootCause().hasMessageContaining("allowedOrigins"));
  }

  @Test
  @DisplayName("prod에서 JWT_SECRET이 없으면 기동에 실패한다")
  void startup_missingJwtSecret_fails() {
    assertJwtSecretRejected("JWT_SECRET=");
  }

  @Test
  @DisplayName("JWT_SECRET이 32자보다 짧으면 기동에 실패한다")
  void startup_shortJwtSecret_fails() {
    assertJwtSecretRejected("JWT_SECRET=" + "a".repeat(31));
  }

  @Test
  @DisplayName("prod에서 메일 계정이나 비밀번호가 없으면 기동에 실패한다")
  void startup_missingMailAccount_fails() {
    assertMailAccountRejected("MAIL_USERNAME=", MAIL_PASSWORD, "username");
    assertMailAccountRejected(MAIL_USERNAME, "MAIL_PASSWORD=", "password");
  }

  private void assertMailAccountRejected(String username, String password, String missingField) {
    contextRunner
        .withSystemProperties("REDIS_HOST=redis", "CORS_ALLOWED_ORIGINS=https://a.kr", JWT_SECRET)
        // 시스템 속성은 빈 값을 넣으면 지워져서, 실행 환경에 같은 이름의 환경 변수가 있으면 그 값을 읽는다
        .withPropertyValues(username, password)
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("'" + missingField + "'"));
  }

  private void assertJwtSecretRejected(String jwtSecret) {
    contextRunner
        .withSystemProperties(
            "REDIS_HOST=redis",
            "CORS_ALLOWED_ORIGINS=https://a.kr",
            jwtSecret,
            MAIL_USERNAME,
            MAIL_PASSWORD)
        .run(
            context -> assertThat(context).getFailure().rootCause().hasMessageContaining("secret"));
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties({
    CorsProperties.class,
    JwtProperties.class,
    MailAccountProperties.class
  })
  static class CorsPropertiesConfig {}
}
