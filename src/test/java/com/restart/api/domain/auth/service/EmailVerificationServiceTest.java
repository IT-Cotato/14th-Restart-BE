package com.restart.api.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.restart.api.domain.auth.dto.request.ConfirmEmailVerificationRequest;
import com.restart.api.domain.auth.dto.request.SendEmailVerificationRequest;
import com.restart.api.domain.auth.exception.AuthErrorCode;
import com.restart.api.domain.auth.repository.EmailVerificationRepository;
import com.restart.api.domain.auth.repository.VerificationResult;
import com.restart.api.domain.user.exception.UserErrorCode;
import com.restart.api.domain.user.repository.UserRepository;
import com.restart.api.global.exception.BusinessException;
import com.restart.api.global.exception.ErrorCode;
import com.restart.api.infra.mail.MailErrorCode;
import com.restart.api.infra.mail.VerificationMailSender;
import java.time.Duration;
import java.util.Locale;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

  private static final String EMAIL = "user@example.com";
  private static final Duration CODE_EXPIRATION = Duration.ofMinutes(10);
  private static final Duration RESEND_INTERVAL = Duration.ofMinutes(1);

  @Mock private UserRepository userRepository;
  @Mock private EmailVerificationRepository emailVerificationRepository;
  @Mock private VerificationMailSender verificationMailSender;
  @Captor private ArgumentCaptor<String> codeCaptor;

  private EmailVerificationService emailVerificationService;

  @BeforeEach
  void setUp() {
    emailVerificationService =
        new EmailVerificationService(
            userRepository,
            emailVerificationRepository,
            verificationMailSender,
            new EmailVerificationProperties(
                CODE_EXPIRATION, RESEND_INTERVAL, 10, 5, Duration.ofMinutes(30)));
  }

  @Test
  @DisplayName("소문자로 바꾼 이메일로 숫자 5자리를 저장하고 같은 번호를 메일로 보낸다")
  void send_newEmail_savesAndSendsSameCode() {
    given(emailVerificationRepository.lockResend(EMAIL, RESEND_INTERVAL)).willReturn(true);

    emailVerificationService.send(new SendEmailVerificationRequest("User@Example.com"));

    then(emailVerificationRepository)
        .should()
        .saveCode(eq(EMAIL), codeCaptor.capture(), eq(CODE_EXPIRATION));
    assertThat(codeCaptor.getValue()).matches("[0-9]{5}");
    then(verificationMailSender).should().send(EMAIL, codeCaptor.getValue(), CODE_EXPIRATION);
    then(emailVerificationRepository).should(never()).unlockResend(any());
  }

  @Test
  @DisplayName("이미 가입된 이메일이면 메일을 보내지 않는다")
  void send_registeredEmail_throwsDuplicated() {
    given(userRepository.existsByEmail(EMAIL)).willReturn(true);

    assertError(
        () -> emailVerificationService.send(new SendEmailVerificationRequest(EMAIL)),
        UserErrorCode.USER_EMAIL_DUPLICATED);
    then(verificationMailSender).shouldHaveNoInteractions();
  }

  @Test
  @DisplayName("재발송 제한 시간이면 기존 번호를 유지하고 메일을 보내지 않는다")
  void send_withinResendInterval_throwsResendLimited() {
    given(emailVerificationRepository.lockResend(EMAIL, RESEND_INTERVAL)).willReturn(false);

    assertError(
        () -> emailVerificationService.send(new SendEmailVerificationRequest(EMAIL)),
        AuthErrorCode.AUTH_VERIFICATION_RESEND_LIMITED);
    then(emailVerificationRepository).should(never()).saveCode(any(), any(), any());
    then(verificationMailSender).shouldHaveNoInteractions();
  }

  @Test
  @DisplayName("하루 발송 횟수를 다 쓰면 메일을 보내지 않는다")
  void send_dailyLimitReached_throwsDailyLimitExceeded() {
    given(emailVerificationRepository.countDailySends(EMAIL)).willReturn(10);

    assertError(
        () -> emailVerificationService.send(new SendEmailVerificationRequest(EMAIL)),
        AuthErrorCode.AUTH_VERIFICATION_DAILY_LIMIT_EXCEEDED);
    then(verificationMailSender).shouldHaveNoInteractions();
  }

  @Test
  @DisplayName("메일 발송에 실패하면 번호를 저장하지 않고 재발송 제한을 푼다")
  void send_mailFailure_unlocksResendWithoutSaving() {
    given(emailVerificationRepository.lockResend(EMAIL, RESEND_INTERVAL)).willReturn(true);
    willThrow(new BusinessException(MailErrorCode.MAIL_SEND_FAILED))
        .given(verificationMailSender)
        .send(anyString(), anyString(), any());

    assertError(
        () -> emailVerificationService.send(new SendEmailVerificationRequest(EMAIL)),
        MailErrorCode.MAIL_SEND_FAILED);
    then(emailVerificationRepository).should().unlockResend(EMAIL);
    then(emailVerificationRepository).should(never()).saveCode(any(), any(), any());
  }

  @Test
  @DisplayName("보낸 뒤 저장에 실패하면 재발송 제한을 유지한다")
  void send_saveFailure_keepsResendLock() {
    given(emailVerificationRepository.lockResend(EMAIL, RESEND_INTERVAL)).willReturn(true);
    willThrow(new IllegalStateException("redis"))
        .given(emailVerificationRepository)
        .saveCode(anyString(), anyString(), any());

    assertThatThrownBy(() -> emailVerificationService.send(new SendEmailVerificationRequest(EMAIL)))
        .isInstanceOf(IllegalStateException.class);
    then(emailVerificationRepository).should(never()).unlockResend(any());
  }

  @Test
  @DisplayName("서버의 기본 Locale이 아랍어여도 0~9로 된 번호를 만든다")
  void send_arabicDefaultLocale_generatesAsciiDigits() {
    given(emailVerificationRepository.lockResend(EMAIL, RESEND_INTERVAL)).willReturn(true);
    Locale original = Locale.getDefault();
    Locale.setDefault(Locale.forLanguageTag("ar-EG"));
    try {
      emailVerificationService.send(new SendEmailVerificationRequest(EMAIL));
    } finally {
      Locale.setDefault(original);
    }

    then(verificationMailSender).should().send(eq(EMAIL), codeCaptor.capture(), any());
    assertThat(codeCaptor.getValue()).matches("[0-9]{5}");
  }

  @Test
  @DisplayName("확인 결과를 불일치와 만료 오류로 구분한다")
  void confirm_failedResult_throwsMatchingError() {
    ConfirmEmailVerificationRequest request =
        new ConfirmEmailVerificationRequest("User@Example.com", "01234");
    given(emailVerificationRepository.verify(eq(EMAIL), eq("01234"), anyInt(), any()))
        .willReturn(VerificationResult.MISMATCH, VerificationResult.EXPIRED);

    assertError(
        () -> emailVerificationService.confirm(request),
        AuthErrorCode.AUTH_VERIFICATION_CODE_MISMATCH);
    assertError(
        () -> emailVerificationService.confirm(request),
        AuthErrorCode.AUTH_VERIFICATION_CODE_EXPIRED);
  }

  private static void assertError(ThrowingCallable call, ErrorCode errorCode) {
    assertThatThrownBy(call)
        .isInstanceOfSatisfying(
            BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo(errorCode));
  }
}
