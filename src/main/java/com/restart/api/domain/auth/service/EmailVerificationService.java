package com.restart.api.domain.auth.service;

import com.restart.api.domain.auth.dto.request.ConfirmEmailVerificationRequest;
import com.restart.api.domain.auth.dto.request.SendEmailVerificationRequest;
import com.restart.api.domain.auth.exception.AuthErrorCode;
import com.restart.api.domain.auth.repository.EmailVerificationRepository;
import com.restart.api.domain.auth.repository.VerificationResult;
import com.restart.api.domain.user.exception.UserErrorCode;
import com.restart.api.domain.user.repository.UserRepository;
import com.restart.api.global.exception.BusinessException;
import com.restart.api.infra.mail.VerificationMailSender;
import java.security.SecureRandom;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/** 메일 발송이 몇 초 걸리므로 그동안 DB 커넥션을 잡지 않도록 트랜잭션을 걸지 않는다. */
@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(EmailVerificationProperties.class)
public class EmailVerificationService {

  private static final int CODE_BOUND = 100_000;

  private final UserRepository userRepository;
  private final EmailVerificationRepository emailVerificationRepository;
  private final VerificationMailSender verificationMailSender;
  private final EmailVerificationProperties properties;
  private final SecureRandom secureRandom = new SecureRandom();

  public void send(SendEmailVerificationRequest request) {
    String email = EmailNormalizer.normalize(request.email());
    if (userRepository.existsByEmail(email)) {
      throw new BusinessException(UserErrorCode.USER_EMAIL_DUPLICATED);
    }
    if (emailVerificationRepository.countDailySends(email) >= properties.maxDailySends()) {
      throw new BusinessException(AuthErrorCode.AUTH_VERIFICATION_DAILY_LIMIT_EXCEEDED);
    }
    if (!emailVerificationRepository.lockResend(email, properties.resendInterval())) {
      throw new BusinessException(AuthErrorCode.AUTH_VERIFICATION_RESEND_LIMITED);
    }

    String code = generateCode();
    try {
      verificationMailSender.send(email, code, properties.codeExpiration());
    } catch (RuntimeException e) {
      // 바로 다시 요청할 수 있게 한다
      emailVerificationRepository.unlockResend(email);
      throw e;
    }
    // 저장하면 틀린 횟수가 초기화된다. 발송에 실패할 때마다 번호를 다시 추측할 수 없도록 보낸 뒤에 저장한다
    emailVerificationRepository.saveCode(email, code, properties.codeExpiration());
  }

  public void confirm(ConfirmEmailVerificationRequest request) {
    VerificationResult result =
        emailVerificationRepository.verify(
            EmailNormalizer.normalize(request.email()),
            request.code(),
            properties.maxAttempts(),
            properties.verifiedExpiration());
    switch (result) {
      case VERIFIED -> {}
      case MISMATCH -> throw new BusinessException(AuthErrorCode.AUTH_VERIFICATION_CODE_MISMATCH);
      case EXPIRED -> throw new BusinessException(AuthErrorCode.AUTH_VERIFICATION_CODE_EXPIRED);
    }
  }

  /** 서버의 기본 Locale에 따라 아라비아 숫자가 아닌 글자로 바뀌지 않게 한다. */
  private String generateCode() {
    return String.format(Locale.ROOT, "%05d", secureRandom.nextInt(CODE_BOUND));
  }
}
