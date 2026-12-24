package com.restart.api.global.security;

import com.restart.api.global.exception.CommonErrorCode;
import com.restart.api.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/** 인증 실패를 401로 응답한다. 토큰이 없는지, 만료됐는지, 유효하지 않은지를 에러 코드로 구분한다. */
@Component
@RequiredArgsConstructor
public class ApiAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final SecurityErrorResponder responder;

  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException authException)
      throws IOException {
    responder.respond(response, resolveErrorCode(authException));
  }

  private static ErrorCode resolveErrorCode(AuthenticationException exception) {
    if (isExpired(exception)) {
      return CommonErrorCode.AUTH_EXPIRED_TOKEN;
    }
    // Bearer 토큰이 있지만 형식, 서명, 클레임이 잘못된 경우
    if (exception instanceof OAuth2AuthenticationException) {
      return CommonErrorCode.AUTH_INVALID_TOKEN;
    }
    return CommonErrorCode.AUTH_UNAUTHORIZED;
  }

  private static boolean isExpired(AuthenticationException exception) {
    return exception.getCause() instanceof JwtValidationException cause
        && cause.getErrors().stream()
            .anyMatch(error -> JwtExpirationValidator.EXPIRED_TOKEN.equals(error.getErrorCode()));
  }
}
