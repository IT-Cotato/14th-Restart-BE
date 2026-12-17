package com.restart.api.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.restart.api.global.exception.CommonErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import tools.jackson.databind.json.JsonMapper;

class SecurityErrorResponderTest {

  private final SecurityErrorResponder responder =
      new SecurityErrorResponder(JsonMapper.builder().build());

  @Test
  @DisplayName("인증 실패는 401 AUTH_UNAUTHORIZED로 응답한다")
  void authenticationEntryPoint_authenticationFailed_returns401Unauthorized() throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();

    new ApiAuthenticationEntryPoint(responder)
        .commence(
            new MockHttpServletRequest(), response, new InsufficientAuthenticationException("x"));

    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getContentType()).startsWith("application/json");
    assertThat(response.getContentAsString())
        .contains("\"success\":false", "\"code\":\"AUTH_UNAUTHORIZED\"", "\"data\":null");
  }

  @Test
  @DisplayName("인가 실패는 403 AUTH_FORBIDDEN으로 응답한다")
  void accessDeniedHandler_accessDenied_returns403Forbidden() throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();

    new ApiAccessDeniedHandler(responder)
        .handle(new MockHttpServletRequest(), response, new AccessDeniedException("x"));

    assertThat(response.getStatus()).isEqualTo(CommonErrorCode.AUTH_FORBIDDEN.getStatus().value());
    assertThat(response.getContentAsString()).contains("\"code\":\"AUTH_FORBIDDEN\"");
  }
}
