package com.restart.api.global.common;

import com.restart.api.global.exception.ErrorCode;

/**
 * 모든 API의 공통 응답 구조. 성공과 실패 모두 이 구조로 내려보내고, HTTP Status도 함께 정확하게 설정한다.
 *
 * <p>값이 없는 필드도 응답에서 빼지 않고 null로 내려보낸다(FE가 필드 유무로 분기하지 않게 하기 위함).
 */
public record ApiResponse<T>(boolean success, String code, String message, T data) {

  private static final String SUCCESS_CODE = "SUCCESS";
  private static final String SUCCESS_MESSAGE = "요청에 성공했습니다.";

  public static <T> ApiResponse<T> success(T data) {
    return new ApiResponse<>(true, SUCCESS_CODE, SUCCESS_MESSAGE, data);
  }

  /**
   * 삭제처럼 돌려줄 데이터가 없는 성공 응답. 컨벤션상 data는 null이다.
   *
   * <p>이름이 success()면 record 컴포넌트 success의 접근자와 충돌하므로 다른 이름을 쓴다.
   */
  public static ApiResponse<Void> emptySuccess() {
    return new ApiResponse<>(true, SUCCESS_CODE, SUCCESS_MESSAGE, null);
  }

  public static ApiResponse<Void> error(ErrorCode errorCode) {
    return new ApiResponse<>(false, errorCode.getCode(), errorCode.getMessage(), null);
  }

  /** Validation 실패처럼 data에 오류 상세를 담아야 할 때 쓴다. */
  public static <T> ApiResponse<T> error(ErrorCode errorCode, T data) {
    return new ApiResponse<>(false, errorCode.getCode(), errorCode.getMessage(), data);
  }
}
