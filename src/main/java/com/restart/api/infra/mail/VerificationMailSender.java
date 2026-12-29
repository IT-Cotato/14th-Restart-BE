package com.restart.api.infra.mail;

import com.restart.api.global.exception.BusinessException;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** 회원가입 이메일 인증번호를 메일로 보낸다. */
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(MailAccountProperties.class)
public class VerificationMailSender {

  private static final String SUBJECT = "[리스타트] 이메일 인증번호 안내";
  private static final String BODY =
      """
      안녕하세요, 리스타트입니다.

      회원가입을 계속하려면 아래 인증번호를 입력해 주세요.

      인증번호: %s

      인증번호는 %d분 동안 사용할 수 있습니다.
      본인이 요청하지 않았다면 이 메일을 무시해 주세요.
      """;

  /** 메일 서버 응답 맨 앞의 코드. 예: {@code 550-5.4.5 Daily user sending limit exceeded}의 {@code 550-5.4.5} */
  private static final Pattern SMTP_CODE =
      Pattern.compile("\\d{3}(?=[ -])(?:[ -]\\d\\.\\d{1,3}\\.\\d{1,3})?");

  private final JavaMailSender mailSender;
  private final MailAccountProperties account;

  /**
   * @param validity 인증번호 유효 시간. 저장소의 만료 시간과 안내 문구가 어긋나지 않도록 호출하는 쪽에서 받는다.
   */
  public void send(String to, String code, Duration validity) {
    SimpleMailMessage message = new SimpleMailMessage();
    message.setFrom(account.username());
    message.setTo(to);
    message.setSubject(SUBJECT);
    message.setText(BODY.formatted(code, validity.toMinutes()));

    try {
      mailSender.send(message);
    } catch (MailException e) {
      throw new BusinessException(MailErrorCode.MAIL_SEND_FAILED, describe(e));
    }
  }

  /** 메일 서버의 오류 메시지에는 수신자 주소가 들어 있을 수 있어 로그에는 예외 종류와 응답 코드만 남긴다. */
  private static String describe(MailException e) {
    Exception failure = e;
    if (e instanceof MailSendException sendException
        && sendException.getMessageExceptions().length > 0) {
      failure = sendException.getMessageExceptions()[0];
    }
    Throwable cause = NestedExceptionUtils.getMostSpecificCause(failure);
    return "메일 발송 실패: %s, 원인: %s, 응답 코드: %s"
        .formatted(e.getClass().getSimpleName(), cause.getClass().getSimpleName(), smtpCode(cause));
  }

  private static String smtpCode(Throwable cause) {
    if (cause.getMessage() == null) {
      return "없음";
    }
    Matcher matcher = SMTP_CODE.matcher(cause.getMessage());
    return matcher.lookingAt() ? matcher.group() : "없음";
  }
}
