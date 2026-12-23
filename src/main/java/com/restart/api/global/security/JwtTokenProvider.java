package com.restart.api.global.security;

import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Access Token을 발급한다. subject는 회원 ID, role 클레임은 권한이다. */
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

  public static final String ROLE_CLAIM = "role";

  private final JwtEncoder jwtEncoder;
  private final JwtProperties properties;
  private final Clock clock;

  public String createAccessToken(Long userId, String role) {
    Instant now = clock.instant();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .subject(String.valueOf(userId))
            .claim(ROLE_CLAIM, role)
            .issuedAt(now)
            .expiresAt(now.plus(properties.accessTokenExpiration()))
            .build();
    JwsHeader header = JwsHeader.with(JwtConfig.ALGORITHM).build();
    return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }
}
