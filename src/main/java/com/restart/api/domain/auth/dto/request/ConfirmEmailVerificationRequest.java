package com.restart.api.domain.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConfirmEmailVerificationRequest(
    @Schema(example = "user@example.com")
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "이메일 형식이 아닙니다.")
        @Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
        String email,
    @Schema(description = "메일로 받은 숫자 5자리. 0으로 시작할 수 있어 문자열로 보낸다.", example = "01234")
        @NotNull(message = "인증번호는 필수입니다.")
        @Pattern(regexp = "[0-9]{5}", message = "인증번호는 숫자 5자리여야 합니다.")
        String code) {

  /** 요청이 로그에 찍혀도 인증번호가 남지 않게 한다. */
  @Override
  public String toString() {
    return "ConfirmEmailVerificationRequest[code=****]";
  }
}
