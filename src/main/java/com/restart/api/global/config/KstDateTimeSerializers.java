package com.restart.api.global.config;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/** 응답의 일시를 KST로 변환한다. Instant는 spring.jackson.time-zone을 설정해도 UTC로 나가서 직접 변환한다. */
@JacksonComponent
public class KstDateTimeSerializers {

  public static class InstantSerializer extends ValueSerializer<Instant> {

    @Override
    public void serialize(Instant value, JsonGenerator generator, SerializationContext context) {
      generator.writeString(formatKst(value));
    }
  }

  public static class OffsetDateTimeSerializer extends ValueSerializer<OffsetDateTime> {

    @Override
    public void serialize(
        OffsetDateTime value, JsonGenerator generator, SerializationContext context) {
      generator.writeString(formatKst(value.toInstant()));
    }
  }

  private static String formatKst(Instant value) {
    return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(value.atZone(ClockConfig.SEOUL));
  }
}
