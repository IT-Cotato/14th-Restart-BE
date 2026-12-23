package com.restart.api.global.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.restart.api.global.config.ClockConfig;
import com.restart.api.global.config.SecurityConfig;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** 실제 필터 체인으로 토큰 발급부터 검증, 권한 확인까지 본다. */
@WebMvcTest(controllers = JwtAuthenticationTest.TokenController.class)
@Import({
  SecurityConfig.class,
  JwtConfig.class,
  JwtTokenProvider.class,
  SecurityErrorResponder.class,
  ApiAuthenticationEntryPoint.class,
  ApiAccessDeniedHandler.class,
  JwtAuthenticationTest.TokenController.class
})
class JwtAuthenticationTest {

  private static final Instant NOW = Instant.parse("2026-12-24T03:00:00Z");
  private static final Duration EXPIRATION = Duration.ofMinutes(30);

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProperties properties;
  @Autowired private JwtEncoder jwtEncoder;

  @Test
  @DisplayName("유효한 토큰이면 회원 ID로 인증된다")
  void request_validToken_authenticatesUser() throws Exception {
    requestWithToken("/test/me", tokenIssuedAt(NOW, "USER"))
        .andExpect(status().isOk())
        .andExpect(content().string("1"));
  }

  @Test
  @DisplayName("만료 1초 전의 토큰은 유효하다")
  void request_tokenJustBeforeExpiration_isAccepted() throws Exception {
    String token = tokenIssuedAt(NOW.minus(EXPIRATION).plusSeconds(1), "USER");

    requestWithToken("/test/me", token).andExpect(status().isOk());
  }

  @Test
  @DisplayName("만료 시각이 된 토큰은 AUTH_EXPIRED_TOKEN으로 응답한다")
  void request_expiredToken_returnsExpiredCode() throws Exception {
    requestWithToken("/test/me", tokenIssuedAt(NOW.minus(EXPIRATION), "USER"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_EXPIRED_TOKEN"));
  }

  @Test
  @DisplayName("다른 키로 서명한 토큰은 AUTH_INVALID_TOKEN으로 응답한다")
  void request_tokenSignedWithOtherKey_returnsInvalidCode() throws Exception {
    JwtProperties otherKey = new JwtProperties("x".repeat(32), EXPIRATION);
    String token =
        new JwtTokenProvider(new JwtConfig().jwtEncoder(otherKey), otherKey, fixedClock(NOW))
            .createAccessToken(1L, "ADMIN");

    requestWithToken("/test/me", token)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
  }

  @Test
  @DisplayName("JWT 형식이 아닌 토큰은 AUTH_INVALID_TOKEN으로 응답한다")
  void request_malformedToken_returnsInvalidCode() throws Exception {
    requestWithToken("/test/me", "not-a-jwt")
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
  }

  @Test
  @DisplayName("만료 시각이 없는 토큰은 AUTH_INVALID_TOKEN으로 응답한다")
  void request_tokenWithoutExpiration_returnsInvalidCode() throws Exception {
    String token =
        jwtEncoder
            .encode(
                JwtEncoderParameters.from(
                    JwsHeader.with(JwtConfig.ALGORITHM).build(),
                    JwtClaimsSet.builder().subject("1").claim("role", "USER").build()))
            .getTokenValue();

    requestWithToken("/test/me", token)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
  }

  @Test
  @DisplayName("USER 토큰으로 ADMIN API를 호출하면 403으로 응답한다")
  void request_userTokenToAdminApi_returns403() throws Exception {
    requestWithToken("/test/admin", tokenIssuedAt(NOW, "USER"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
  }

  @Test
  @DisplayName("ADMIN 토큰으로 ADMIN API를 호출할 수 있다")
  void request_adminTokenToAdminApi_isAccepted() throws Exception {
    requestWithToken("/test/admin", tokenIssuedAt(NOW, "ADMIN")).andExpect(status().isOk());
  }

  @Test
  @DisplayName("공개 인증 API는 만료되거나 잘못된 토큰이 있어도 막지 않는다")
  void request_badTokenToPublicAuthApi_isPermitted() throws Exception {
    String expired = tokenIssuedAt(NOW.minus(EXPIRATION), "USER");

    for (String token : List.of(expired, "not-a-jwt")) {
      mockMvc
          .perform(post("/api/v1/auth/test").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
          .andExpect(status().isOk());
    }
  }

  private String tokenIssuedAt(Instant issuedAt, String role) {
    return new JwtTokenProvider(jwtEncoder, properties, fixedClock(issuedAt))
        .createAccessToken(1L, role);
  }

  private ResultActions requestWithToken(String path, String token) throws Exception {
    return mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
  }

  private static Clock fixedClock(Instant instant) {
    return Clock.fixed(instant, ClockConfig.SEOUL);
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClockConfig {

    @Bean
    Clock clock() {
      return fixedClock(NOW);
    }
  }

  @RestController
  static class TokenController {

    @GetMapping("/test/me")
    public String me(@AuthenticationPrincipal Jwt jwt) {
      return jwt.getSubject();
    }

    @PostMapping("/api/v1/auth/test")
    public String auth() {
      return "ok";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/test/admin")
    public String admin() {
      return "ok";
    }
  }
}
