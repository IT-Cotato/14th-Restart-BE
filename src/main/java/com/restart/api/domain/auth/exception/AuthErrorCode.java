package com.restart.api.domain.auth.exception;

import com.restart.api.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AuthErrorCode implements ErrorCode {
  AUTH_LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
  AUTH_VERIFICATION_CODE_MISMATCH(HttpStatus.BAD_REQUEST, "인증번호가 일치하지 않습니다."),
  /** 만료, 재발송, 입력 횟수 초과를 구분하지 않는다. 사용자가 할 일이 재발송으로 같다. */
  AUTH_VERIFICATION_CODE_EXPIRED(HttpStatus.BAD_REQUEST, "인증번호를 더 이상 사용할 수 없습니다. 인증번호를 다시 받아 주세요."),
  AUTH_VERIFICATION_RESEND_LIMITED(
      HttpStatus.TOO_MANY_REQUESTS, "인증번호는 1분에 한 번만 받을 수 있습니다. 잠시 후 다시 시도해 주세요."),
  AUTH_VERIFICATION_DAILY_LIMIT_EXCEEDED(
      HttpStatus.TOO_MANY_REQUESTS, "하루에 받을 수 있는 인증번호 횟수를 넘었습니다. 24시간 뒤에 다시 시도해 주세요.");

  private final HttpStatus status;
  private final String message;

  @Override
  public String getCode() {
    return name();
  }
}
