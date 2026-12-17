package com.restart.api.global.security;

import com.restart.api.global.common.ApiResponse;
import com.restart.api.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Security 필터 단계의 인증/인가 실패를 ApiResponse로 응답한다. 필터는 DispatcherServlet 앞에서 동작해서
 * GlobalExceptionHandler가 잡지 못하므로 따로 쓴다.
 */
@Component
@RequiredArgsConstructor
public class SecurityErrorResponder {

  private final JsonMapper jsonMapper;

  public void respond(HttpServletResponse response, ErrorCode errorCode) throws IOException {
    response.setStatus(errorCode.getStatus().value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    jsonMapper.writeValue(response.getOutputStream(), ApiResponse.error(errorCode));
  }
}
