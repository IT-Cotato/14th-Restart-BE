package com.restart.api.global.security;

import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** 기본 검증기는 만료와 다른 오류를 같은 코드로 알려 준다. FE가 만료일 때만 재발급을 호출하도록 만료 전용 코드를 쓴다. */
@RequiredArgsConstructor
public class JwtExpirationValidator implements OAuth2TokenValidator<Jwt> {

  static final String EXPIRED_TOKEN = "expired_token";

  private final Clock clock;

  @Override
  public OAuth2TokenValidatorResult validate(Jwt token) {
    Instant expiresAt = token.getExpiresAt();
    if (expiresAt == null) {
      return failure(OAuth2ErrorCodes.INVALID_TOKEN, "만료 시각이 없는 토큰");
    }
    if (!clock.instant().isBefore(expiresAt)) {
      return failure(EXPIRED_TOKEN, "만료된 토큰");
    }
    return OAuth2TokenValidatorResult.success();
  }

  private static OAuth2TokenValidatorResult failure(String code, String description) {
    return OAuth2TokenValidatorResult.failure(new OAuth2Error(code, description, null));
  }
}
