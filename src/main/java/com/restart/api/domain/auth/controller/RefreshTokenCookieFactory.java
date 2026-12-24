package com.restart.api.domain.auth.controller;

import com.restart.api.domain.auth.service.RefreshTokenProperties;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenCookieFactory {

  static final String COOKIE_NAME = "refreshToken";
  private static final String COOKIE_PATH = "/api/v1/auth";

  private final RefreshTokenProperties properties;

  public ResponseCookie create(String refreshToken) {
    return build(refreshToken, properties.expiration());
  }

  /** 브라우저가 쿠키를 지우게 한다. 이름과 Path가 발급할 때와 같아야 지워진다. */
  public ResponseCookie expire() {
    return build("", Duration.ZERO);
  }

  private static ResponseCookie build(String value, Duration maxAge) {
    return ResponseCookie.from(COOKIE_NAME, value)
        .httpOnly(true)
        .secure(true)
        .sameSite("Lax")
        .path(COOKIE_PATH)
        .maxAge(maxAge)
        .build();
  }
}
