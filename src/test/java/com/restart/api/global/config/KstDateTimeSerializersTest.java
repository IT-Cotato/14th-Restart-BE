package com.restart.api.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.json.JsonMapper;

/** 직접 만든 mapper가 아니라 Spring Boot가 만드는 JsonMapper에 실제로 등록되는지까지 확인한다. */
class KstDateTimeSerializersTest {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
          .withUserConfiguration(KstDateTimeSerializers.class);

  @Test
  @DisplayName("Instant는 KST 오프셋을 붙여 내려보낸다")
  void serialize_instant_writesKstOffset() {
    assertJson(Instant.parse("2026-11-08T05:30:00Z"), "\"2026-11-08T14:30:00+09:00\"");
  }

  @Test
  @DisplayName("OffsetDateTime은 같은 시점의 KST로 변환한다")
  void serialize_offsetDateTime_convertsToKst() {
    assertJson(OffsetDateTime.parse("2026-11-08T05:30:00Z"), "\"2026-11-08T14:30:00+09:00\"");
  }

  @Test
  @DisplayName("LocalDate는 변환하지 않는다")
  void serialize_localDate_keepsDate() {
    assertJson(LocalDate.of(2026, 11, 8), "\"2026-11-08\"");
  }

  private void assertJson(Object value, String expected) {
    contextRunner.run(context ->
        assertThat(context.getBean(JsonMapper.class).writeValueAsString(value))
            .isEqualTo(expected));
  }
}
