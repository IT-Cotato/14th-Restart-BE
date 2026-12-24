package com.restart.api.domain.auth.dto.request;

import com.restart.api.domain.user.entity.AgreementType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AgreementRequest(
    @NotNull(message = "약관 종류는 필수입니다.") AgreementType type,
    @Schema(description = "화면에 보여 준 약관 버전", example = "1.0") @NotBlank(message = "약관 버전은 필수입니다.")
        String version) {}
