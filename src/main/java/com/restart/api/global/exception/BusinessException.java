package com.restart.api.global.exception;

import lombok.Getter;

/** 비즈니스 규칙 위반을 알리는 예외. 도메인별 ErrorCode를 담아 던지면 GlobalExceptionHandler가 응답으로 바꾼다. */
@Getter
public class BusinessException extends RuntimeException {

  private final transient ErrorCode errorCode;

  public BusinessException(ErrorCode errorCode) {
    super(errorCode.getMessage());
    this.errorCode = errorCode;
  }

  /** 로그에 남길 상세 사유가 따로 있을 때 쓴다. 응답 메시지는 ErrorCode의 message를 그대로 쓴다. */
  public BusinessException(ErrorCode errorCode, String detail) {
    super(detail);
    this.errorCode = errorCode;
  }
}
