package com.restart.api.global.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/**
 * 오프셋 페이지 응답. ApiResponse의 data 안에 담긴다. page는 0부터 시작한다.
 *
 * <p>Spring Data의 Page를 그대로 직렬화하면 내부 구현 필드가 노출되고 버전에 따라 구조가 바뀌므로, 컨벤션 구조로 옮겨 담는다.
 */
public record PageResponse<T>(
    List<T> content, int page, int size, long totalElements, int totalPages, boolean hasNext) {

  public static <T> PageResponse<T> from(Page<T> page) {
    return new PageResponse<>(
        page.getContent(),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.getTotalPages(),
        page.hasNext());
  }

  /** Entity 페이지를 응답 DTO 페이지로 바꿔 담는다. */
  public static <E, T> PageResponse<T> from(Page<E> page, Function<? super E, ? extends T> mapper) {
    return from(page.map(mapper));
  }
}
