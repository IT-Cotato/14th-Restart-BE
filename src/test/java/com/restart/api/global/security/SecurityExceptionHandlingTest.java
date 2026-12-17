package com.restart.api.global.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.restart.api.global.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = SecurityExceptionHandlingTest.SecuredController.class)
@Import({
  SecurityConfig.class,
  SecurityErrorResponder.class,
  ApiAuthenticationEntryPoint.class,
  ApiAccessDeniedHandler.class,
  SecurityExceptionHandlingTest.SecuredController.class
})
class SecurityExceptionHandlingTest {

  @Autowired private MockMvc mockMvc;

  @Test
  @DisplayName("익명 사용자의 메서드 보안 거부는 401로 응답한다")
  void methodSecurity_anonymousUser_returns401() throws Exception {
    mockMvc
        .perform(get("/test/admin"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
  }

  @Test
  @DisplayName("권한이 부족한 사용자의 메서드 보안 거부는 403으로 응답한다")
  void methodSecurity_insufficientRole_returns403() throws Exception {
    mockMvc
        .perform(get("/test/admin").with(user("member").roles("USER")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
  }

  @Test
  @DisplayName("Controller에서 난 인증 예외는 500이 아니라 401로 응답한다")
  void controller_authenticationException_returns401() throws Exception {
    mockMvc
        .perform(get("/test/bad-credentials"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
  }

  @Test
  @DisplayName("인증 중 시스템 오류는 401이 아니라 500으로 응답한다")
  void controller_authenticationSystemError_returns500() throws Exception {
    mockMvc
        .perform(get("/test/auth-system-error"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("COMMON_INTERNAL_ERROR"));
  }

  @TestConfiguration
  @EnableMethodSecurity
  static class MethodSecurityConfig {}

  @RestController
  static class SecuredController {

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/test/admin")
    public String admin() {
      return "ok";
    }

    @GetMapping("/test/bad-credentials")
    public String badCredentials() {
      throw new BadCredentialsException("내부 사유");
    }

    @GetMapping("/test/auth-system-error")
    public String authSystemError() {
      throw new InternalAuthenticationServiceException("DB 연결 실패");
    }
  }
}
