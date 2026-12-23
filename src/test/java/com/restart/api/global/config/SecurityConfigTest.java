package com.restart.api.global.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.restart.api.global.security.ApiAccessDeniedHandler;
import com.restart.api.global.security.ApiAuthenticationEntryPoint;
import com.restart.api.global.security.JwtConfig;
import com.restart.api.global.security.SecurityErrorResponder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(
    controllers = SecurityConfigTest.PingController.class,
    properties = "app.cors.allowed-origins=http://localhost:3000")
@Import({
  SecurityConfig.class,
  SecurityErrorResponder.class,
  ApiAuthenticationEntryPoint.class,
  ApiAccessDeniedHandler.class,
  JwtConfig.class,
  ClockConfig.class,
  SecurityConfigTest.PingController.class
})
class SecurityConfigTest {

  private static final String ALLOWED_ORIGIN = "http://localhost:3000";

  @Autowired private MockMvc mockMvc;

  @Test
  @DisplayName("공개로 지정하지 않은 API는 토큰이 없으면 401로 응답한다")
  void filterChain_protectedPathWithoutToken_returns401() throws Exception {
    mockMvc
        .perform(get("/test/ping"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
  }

  @Test
  @DisplayName("인증 API의 POST 요청은 토큰 없이 허용한다")
  void filterChain_authPostWithoutToken_isPermitted() throws Exception {
    mockMvc.perform(post("/api/v1/auth/test")).andExpect(status().isOk());
  }

  @Test
  @DisplayName("허용한 Origin의 preflight는 자격증명을 허용한다")
  void cors_preflightFromAllowedOrigin_allowsCredentials() throws Exception {
    mockMvc
        .perform(
            options("/test/ping")
                .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
  }

  @Test
  @DisplayName("허용하지 않은 Origin의 preflight는 거부한다")
  void cors_preflightFromDisallowedOrigin_isRejected() throws Exception {
    mockMvc
        .perform(
            options("/test/ping")
                .header(HttpHeaders.ORIGIN, "https://evil.example.com")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
        .andExpect(status().isForbidden());
  }

  @RestController
  static class PingController {

    @GetMapping("/test/ping")
    String ping() {
      return "pong";
    }

    @PostMapping("/api/v1/auth/test")
    String auth() {
      return "ok";
    }
  }
}
