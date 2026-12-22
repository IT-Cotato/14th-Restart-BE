package com.restart.api.global.exception;

import org.springframework.http.HttpStatus;

/**
 * 도메인별 에러 코드 enum이 구현하는 공통 인터페이스. 예: {@code ProgramErrorCode implements ErrorCode}.
 *
 * <p>code는 {@code {도메인}_{의미}} 형식의 UPPER_SNAKE_CASE 문자열이다. 예: {@code PROGRAM_NOT_FOUND}.
 */
public interface ErrorCode {

  HttpStatus getStatus();

  String getCode();

  String getMessage();
}
