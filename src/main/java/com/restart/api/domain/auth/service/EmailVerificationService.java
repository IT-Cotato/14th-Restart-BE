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
    if (!emailVerificationRepository.lockResend(email, properties.resendInterval())) {
      throw new BusinessException(AuthErrorCode.AUTH_VERIFICATION_RESEND_LIMITED);
    }

    try {
      String code = generateCode();
      emailVerificationRepository.saveCode(email, code, properties.codeExpiration());
      verificationMailSender.send(email, code, properties.codeExpiration());
    } catch (RuntimeException e) {
      // 바로 다시 요청할 수 있게 한다. 실패로 끝나도 메일은 도착했을 수 있으므로 번호는 지우지 않는다
      emailVerificationRepository.unlockResend(email);
      throw e;
    }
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

  private String generateCode() {
    return "%05d".formatted(secureRandom.nextInt(CODE_BOUND));
  }
}
