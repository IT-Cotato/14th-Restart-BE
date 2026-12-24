package com.restart.api.domain.auth.dto.request;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;

public class NotBefore1900Validator implements ConstraintValidator<NotBefore1900, LocalDate> {

  @Override
  public boolean isValid(LocalDate date, ConstraintValidatorContext context) {
    // 값이 없는 오류는 @NotNull이 따로 알려 준다
    return date == null || date.getYear() >= 1900;
  }
}
