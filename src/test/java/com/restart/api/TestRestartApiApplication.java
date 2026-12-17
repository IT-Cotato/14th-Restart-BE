package com.restart.api;

import org.springframework.boot.SpringApplication;

/**
 * Testcontainers로 MySQL/Redis를 띄워서 로컬 실행한다 (./gradlew bootTestRun).
 *
 * <p>로컬 개발 경로이므로 local 프로필(CORS 허용 Origin, SQL 로그)을 함께 켠다. DB/Redis 접속 정보는 Testcontainers가 덮어쓴다.
 */
public class TestRestartApiApplication {

  public static void main(String[] args) {
    SpringApplication.from(RestartApiApplication::main)
        .with(TestcontainersConfiguration.class)
        .withAdditionalProfiles("local")
        .run(args);
  }
}
