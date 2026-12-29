package com.restart.api.infra.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.restart.api.global.exception.BusinessException;
import jakarta.mail.SendFailedException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class VerificationMailSenderTest {

  private static final String FROM = "restart@example.com";
  private static final String TO = "user@example.com";
  private static final String CODE = "012345";

  @Mock private JavaMailSender mailSender;
  @Captor private ArgumentCaptor<SimpleMailMessage> messageCaptor;

  private VerificationMailSender verificationMailSender;

  @BeforeEach
  void setUp() {
    verificationMailSender =
        new VerificationMailSender(mailSender, new MailAccountProperties(FROM, "password"));
  }

  @Test
  @DisplayName("설정한 계정으로 수신자에게 인증번호와 유효 시간을 보낸다")
  void send_validRequest_sendsCodeAndValidity() {
    verificationMailSender.send(TO, CODE, Duration.ofMinutes(10));

    then(mailSender).should().send(messageCaptor.capture());
    SimpleMailMessage message = messageCaptor.getValue();
    assertThat(message.getFrom()).isEqualTo(FROM);
    assertThat(message.getTo()).containsExactly(TO);
    assertThat(message.getSubject()).isEqualTo("[리스타트] 이메일 인증번호 안내");
    assertThat(message.getText()).contains("인증번호: 012345", "10분 동안");
  }

  @Test
  @DisplayName("메일 서버에 연결하지 못하면 MAIL_SEND_FAILED로 알리고 원인 종류를 남긴다")
  void send_connectionFailure_throwsMailSendFailed() {
    BusinessException thrown =
        sendWithFailure(new MailSendException("연결 실패", new SocketTimeoutException()));

    assertThat(thrown.getErrorCode()).isEqualTo(MailErrorCode.MAIL_SEND_FAILED);
    assertThat(thrown).hasMessageContaining("SocketTimeoutException, 응답 코드: 없음");
  }

  @Test
  @DisplayName("수신자가 거부되면 MAIL_SEND_FAILED로 알리고 로그용 메시지에 이메일과 인증번호 없이 응답 코드만 남긴다")
  void send_rejectedRecipient_hidesPersonalData() {
    BusinessException thrown =
        sendWithFailure(
            new MailSendException(
                Map.of(
                    "message", new SendFailedException("550-5.1.1 <" + TO + "> does not exist"))));

    assertThat(thrown.getErrorCode()).isEqualTo(MailErrorCode.MAIL_SEND_FAILED);
    assertThat(thrown)
        .hasMessageContaining("SendFailedException, 응답 코드: 550-5.1.1")
        .hasMessageNotContainingAny(TO, CODE);
  }

  private BusinessException sendWithFailure(MailException failure) {
    willThrow(failure).given(mailSender).send(any(SimpleMailMessage.class));
    return catchThrowableOfType(
        BusinessException.class,
        () -> verificationMailSender.send(TO, CODE, Duration.ofMinutes(10)));
  }
}
