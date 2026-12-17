package com.restart.api.global.exception;

import com.restart.api.global.common.ApiResponse;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 예외를 ApiResponse 구조로 바꾸는 단일 처리 지점.
 *
 * <p>ResponseEntityExceptionHandler를 상속해서 Spring MVC 표준 예외(404, 405, 415, 타입 불일치 등)도 HTTP Status는
 * 그대로 두고 본문만 ApiResponse로 바꾼다. 응답에는 ErrorCode의 메시지만 쓰고 예외 메시지나 스택 트레이스는 노출하지 않는다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final String BINDING_FAILURE_REASON = "형식이 올바르지 않습니다.";

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException e) {
    ErrorCode errorCode = e.getErrorCode();
    log.warn("BusinessException: code={}, detail={}", errorCode.getCode(), e.getMessage());
    return toResponse(errorCode);
  }

  /** 401/403 판단을 Security 필터에 맡기기 위해 다시 던진다. */
  @ExceptionHandler({AuthenticationException.class, AccessDeniedException.class})
  public void rethrowSecurityException(RuntimeException e) {
    throw e;
  }

  @ExceptionHandler(AuthenticationServiceException.class)
  public ResponseEntity<ApiResponse<Void>> handleAuthenticationSystemError(
      AuthenticationServiceException e) {
    log.error("인증 처리 중 시스템 오류", e);
    return toResponse(CommonErrorCode.COMMON_INTERNAL_ERROR);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
    log.error("처리하지 못한 예외", e);
    return toResponse(CommonErrorCode.COMMON_INTERNAL_ERROR);
  }

  /** {@code @Valid}를 붙인 {@code @RequestBody}, {@code @ModelAttribute} 검증 실패. */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<FieldErrorResponse> errors =
        ex.getBindingResult().getAllErrors().stream()
            .map(error -> toFieldError(error, null))
            .toList();
    return invalidInput(errors);
  }

  /** {@code @RequestParam}, {@code @PathVariable} 등에 붙인 제약 조건 검증 실패. */
  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(
      HandlerMethodValidationException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    if (ex.isForReturnValue()) {
      return handleExceptionInternal(ex, null, headers, status, request);
    }
    List<FieldErrorResponse> errors =
        ex.getParameterValidationResults().stream()
            .flatMap(result ->
                result.getResolvableErrors().stream()
                    .map(error ->
                        toFieldError(error, result.getMethodParameter().getParameterName())))
            .toList();
    return invalidInput(errors);
  }

  /** 위에서 따로 처리하지 않은 Spring MVC 표준 예외는 모두 여기로 모인다. Status는 Spring이 정한 값을 유지한다. */
  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex,
      @Nullable Object body,
      HttpHeaders headers,
      HttpStatusCode statusCode,
      WebRequest request) {
    ErrorCode errorCode = mapStatus(statusCode);
    if (statusCode.is5xxServerError()) {
      log.error("Spring MVC 처리 중 서버 오류", ex);
    } else {
      log.debug("Spring MVC 요청 오류: {}", ex.getMessage());
    }
    return ResponseEntity.status(statusCode).headers(headers).body(ApiResponse.error(errorCode));
  }

  private static ErrorCode mapStatus(HttpStatusCode statusCode) {
    return switch (statusCode.value()) {
      case 404 -> CommonErrorCode.COMMON_NOT_FOUND;
      case 405 -> CommonErrorCode.COMMON_METHOD_NOT_ALLOWED;
      case 415 -> CommonErrorCode.COMMON_UNSUPPORTED_MEDIA_TYPE;
      default ->
          statusCode.is4xxClientError()
              ? CommonErrorCode.COMMON_INVALID_INPUT
              : CommonErrorCode.COMMON_INTERNAL_ERROR;
    };
  }

  private static FieldErrorResponse toFieldError(
      MessageSourceResolvable error, @Nullable String parameterName) {
    if (error instanceof FieldError fieldError) {
      // 타입 변환 실패의 기본 메시지에는 내부 클래스명이 들어 있다
      String reason =
          fieldError.isBindingFailure() ? BINDING_FAILURE_REASON : fieldError.getDefaultMessage();
      return new FieldErrorResponse(fieldError.getField(), reason);
    }
    String field = error instanceof ObjectError ? null : parameterName;
    return new FieldErrorResponse(field, error.getDefaultMessage());
  }

  private static ResponseEntity<Object> invalidInput(List<FieldErrorResponse> errors) {
    ErrorCode errorCode = CommonErrorCode.COMMON_INVALID_INPUT;
    return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode, errors));
  }

  private static ResponseEntity<ApiResponse<Void>> toResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
  }
}
