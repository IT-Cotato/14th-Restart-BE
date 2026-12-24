package com.restart.api.domain.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record SignupRequest(
    @Schema(example = "user@example.com")
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "이메일 형식이 아닙니다.")
        @Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
        String email,
    @Schema(description = "8~64자, 영문/숫자/특수문자를 모두 포함", example = "example-password1!")
        @NotNull(message = "비밀번호는 필수입니다.")
        @Pattern(regexp = PASSWORD_PATTERN, message = "영문, 숫자, 특수문자를 모두 포함해 8~64자로 입력해 주세요.")
        String password,
    @Schema(example = "홍길동")
        @NotBlank(message = "이름은 필수입니다.")
        @Size(max = 50, message = "이름은 50자 이하여야 합니다.")
        String name,
    @Schema(example = "1980-01-01")
        @NotNull(message = "생년월일은 필수입니다.")
        @Past(message = "생년월일은 오늘 이전 날짜여야 합니다.")
        @NotBefore1900(message = "생년월일은 1900년 이후 날짜여야 합니다.")
        LocalDate birthDate,
    @NotNull(message = "약관 동의는 필수입니다.") @RequiredAgreements
        List<@NotNull(message = "약관 동의 항목이 비어 있습니다.") @Valid AgreementRequest> agreements) {

  /** BCrypt는 72바이트까지만 처리하므로 1바이트 문자(공백 제외 ASCII)만 64자까지 받는다. */
  private static final String PASSWORD_PATTERN =
      "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9])[\\x21-\\x7E]{8,64}$";

  /** 요청이 로그에 찍혀도 비밀번호가 남지 않게 한다. */
  @Override
  public String toString() {
    return "SignupRequest[password=****]";
  }
}
