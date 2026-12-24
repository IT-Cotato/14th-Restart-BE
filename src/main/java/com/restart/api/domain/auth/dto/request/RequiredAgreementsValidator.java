package com.restart.api.domain.auth.dto.request;

import com.restart.api.domain.user.entity.AgreementType;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class RequiredAgreementsValidator
    implements ConstraintValidator<RequiredAgreements, List<AgreementRequest>> {

  // TODO(#5): 약관 항목과 필수/선택 여부가 확정되면 반영한다
  private static final Map<AgreementType, String> REQUIRED_VERSIONS =
      Map.of(AgreementType.PRIVACY_POLICY, "1.0");

  @Override
  public boolean isValid(List<AgreementRequest> agreements, ConstraintValidatorContext context) {
    // 항목이 비어 있는 오류는 @NotNull이 따로 알려 준다
    if (agreements == null || agreements.stream().anyMatch(Objects::isNull)) {
      return true;
    }
    return agreements.size() == REQUIRED_VERSIONS.size()
        && REQUIRED_VERSIONS.entrySet().stream()
            .allMatch(required ->
                agreements.contains(new AgreementRequest(required.getKey(), required.getValue())));
  }
}
