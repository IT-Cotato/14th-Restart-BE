package com.restart.api.global.exception;

import org.jspecify.annotations.Nullable;

/** Validation 실패 시 ApiResponse의 data에 담기는 오류. 클래스 단위 검증처럼 특정 필드가 없는 오류는 field가 null이다. */
public record FieldErrorResponse(@Nullable String field, @Nullable String reason) {}
