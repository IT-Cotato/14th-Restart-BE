package com.restart.api.domain.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 비밀번호 규칙은 검사하지 않는다. 규칙이 바뀌어도 기존 회원이 로그인할 수 있어야 한다. */
public record LoginRequest(
    @Schema(example = "user@example.com")
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "이메일 형식이 아닙니다.")
        @Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
        String email,
    @Schema(example = "example-password1!") @NotBlank(message = "비밀번호는 필수입니다.") String password) {

  /** 요청이 로그에 찍혀도 비밀번호가 남지 않게 한다. */
  @Override
  public String toString() {
    return "LoginRequest[password=****]";
  }
}
