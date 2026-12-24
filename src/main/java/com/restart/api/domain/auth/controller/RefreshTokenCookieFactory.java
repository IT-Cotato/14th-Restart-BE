package com.restart.api.domain.auth.controller;

import com.restart.api.domain.auth.service.RefreshTokenProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenCookieFactory {

  private static final String COOKIE_NAME = "refreshToken";
  private static final String COOKIE_PATH = "/api/v1/auth";

  private final RefreshTokenProperties properties;

  public ResponseCookie create(String refreshToken) {
    return ResponseCookie.from(COOKIE_NAME, refreshToken)
        .httpOnly(true)
        .secure(true)
        .sameSite("Lax")
        .path(COOKIE_PATH)
        .maxAge(properties.expiration())
        .build();
  }
}
