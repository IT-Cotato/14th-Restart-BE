package com.restart.api.domain.auth.controller;

import com.restart.api.domain.auth.dto.request.ConfirmEmailVerificationRequest;
import com.restart.api.domain.auth.dto.request.SendEmailVerificationRequest;
import com.restart.api.domain.auth.service.EmailVerificationService;
import com.restart.api.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "auth")
@RestController
@RequestMapping("/api/v1/auth/email-verifications")
@RequiredArgsConstructor
public class EmailVerificationController {

  private final EmailVerificationService emailVerificationService;

  @Operation(
      summary = "이메일 인증번호 발송",
      description =
          "숫자 5자리 인증번호를 메일로 보낸다. 10분 동안 쓸 수 있고, 다시 보내면 이전 번호는 쓸 수 없다. "
              + "이미 가입된 이메일이면 409 USER_EMAIL_DUPLICATED, 1분 안에 다시 요청하면 429 "
              + "AUTH_VERIFICATION_RESEND_LIMITED, 하루 10번을 넘으면 429 "
              + "AUTH_VERIFICATION_DAILY_LIMIT_EXCEEDED, 메일을 보내지 못하면 503 MAIL_SEND_FAILED로 응답한다. "
              + "503이면 바로 다시 요청할 수 있고, 이전에 받은 번호도 그대로 쓸 수 있다.")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ApiResponse<Void> send(@Valid @RequestBody SendEmailVerificationRequest request) {
    emailVerificationService.send(request);
    return ApiResponse.emptySuccess();
  }

  @Operation(
      summary = "이메일 인증번호 확인",
      description =
          "번호가 틀리면 400 AUTH_VERIFICATION_CODE_MISMATCH로 응답한다. 만료되었거나 5번 틀려서 다시 받아야 하면 400 "
              + "AUTH_VERIFICATION_CODE_EXPIRED로 응답한다.")
  @PostMapping("/confirm")
  public ApiResponse<Void> confirm(@Valid @RequestBody ConfirmEmailVerificationRequest request) {
    emailVerificationService.confirm(request);
    return ApiResponse.emptySuccess();
  }
}
