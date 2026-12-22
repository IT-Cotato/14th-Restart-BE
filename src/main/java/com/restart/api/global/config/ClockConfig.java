package com.restart.api.global.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * "오늘"(D-day, 마감 여부)은 Asia/Seoul 기준으로 계산한다. LocalDate.now()를 직접 부르지 않고 이 Clock을 주입받아 쓰면 테스트에서 날짜를
 * 고정할 수 있다.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

  public static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  @Bean
  public Clock clock() {
    return Clock.system(SEOUL);
  }
}
