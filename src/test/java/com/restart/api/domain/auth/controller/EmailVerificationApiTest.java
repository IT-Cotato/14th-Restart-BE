package com.restart.api.domain.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.atLeastOnce;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.restart.api.TestcontainersConfiguration;
import com.restart.api.domain.user.entity.User;
import com.restart.api.domain.user.repository.UserRepository;
import com.restart.api.global.exception.BusinessException;
import com.restart.api.infra.mail.MailErrorCode;
import com.restart.api.infra.mail.VerificationMailSender;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EmailVerificationApiTest {

  private static final String EMAIL = "user@example.com";
  private static final String SEND_URI = "/api/v1/auth/email-verifications";
  private static final String CONFIRM_URI = SEND_URI + "/confirm";

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private StringRedisTemplate redisTemplate;

  /** 테스트가 실제 메일 서버에 접속하지 않게 한다. */
  @MockitoBean private VerificationMailSender verificationMailSender;

  @AfterEach
  void deleteKeys() {
    redisTemplate.delete(redisTemplate.keys("email-verification:*"));
  }

  @Test
  @DisplayName("메일로 받은 번호를 입력하면 대소문자가 다른 이메일이어도 인증된다")
  void confirm_receivedCode_returns200() throws Exception {
    send("User@Example.com")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data").value(nullValue()));

    confirm(EMAIL, sentCode()).andExpect(status().isOk());

    assertThat(redisTemplate.hasKey("email-verification:verified:" + EMAIL)).isTrue();
  }

  @Test
  @DisplayName("번호가 틀리면 400 MISMATCH, 받은 번호가 없으면 400 EXPIRED로 응답한다")
  void confirm_wrongOrMissingCode_returns400() throws Exception {
    send(EMAIL).andExpect(status().isCreated());
    String wrongCode = sentCode().equals("00000") ? "11111" : "00000";

    confirm(EMAIL, wrongCode)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("AUTH_VERIFICATION_CODE_MISMATCH"));
    confirm("other@example.com", "00000")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("AUTH_VERIFICATION_CODE_EXPIRED"));
  }

  @Test
  @DisplayName("1분 안에 다시 요청하면 429로 응답하고 받은 번호는 그대로 쓸 수 있다")
  void send_withinResendInterval_returns429() throws Exception {
    send(EMAIL).andExpect(status().isCreated());

    send(EMAIL)
        .andExpect(status().isTooManyRequests())
        .andExpect(jsonPath("$.code").value("AUTH_VERIFICATION_RESEND_LIMITED"));
    confirm(EMAIL, sentCode()).andExpect(status().isOk());
  }

  @Test
  @DisplayName("이미 가입된 이메일이면 409로 응답한다")
  void send_registeredEmail_returns409() throws Exception {
    userRepository.saveAndFlush(
        User.createWithEmail(EMAIL, "hash", "홍길동", LocalDate.of(1980, 1, 1)));

    send(EMAIL)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("USER_EMAIL_DUPLICATED"));
  }

  @Test
  @DisplayName("메일을 보내지 못하면 503으로 응답하고 바로 다시 요청할 수 있다")
  void send_mailFailure_returns503AndAllowsRetry() throws Exception {
    willThrow(new BusinessException(MailErrorCode.MAIL_SEND_FAILED))
        .willDoNothing()
        .given(verificationMailSender)
        .send(anyString(), anyString(), any());

    send(EMAIL)
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.code").value("MAIL_SEND_FAILED"));
    send(EMAIL).andExpect(status().isCreated());
  }

  @Test
  @DisplayName("발송에 계속 실패해도 틀린 횟수가 초기화되지 않는다")
  void send_repeatedMailFailure_keepsAttempts() throws Exception {
    send(EMAIL).andExpect(status().isCreated());
    String wrongCode = sentCode().equals("00000") ? "11111" : "00000";
    unlockResend();
    willThrow(new BusinessException(MailErrorCode.MAIL_SEND_FAILED))
        .given(verificationMailSender)
        .send(anyString(), anyString(), any());

    for (int i = 0; i < 4; i++) {
      send(EMAIL).andExpect(status().isServiceUnavailable());
      confirm(EMAIL, wrongCode)
          .andExpect(jsonPath("$.code").value("AUTH_VERIFICATION_CODE_MISMATCH"));
    }
    confirm(EMAIL, wrongCode).andExpect(jsonPath("$.code").value("AUTH_VERIFICATION_CODE_EXPIRED"));
  }

  @Test
  @DisplayName("하루 10번을 넘으면 429로 응답한다")
  void send_overDailyLimit_returns429() throws Exception {
    for (int i = 0; i < 10; i++) {
      send(EMAIL).andExpect(status().isCreated());
      unlockResend();
    }

    send(EMAIL)
        .andExpect(status().isTooManyRequests())
        .andExpect(jsonPath("$.code").value("AUTH_VERIFICATION_DAILY_LIMIT_EXCEEDED"));
  }

  @ParameterizedTest
  @CsvSource({
    "not-email, 01234, email",
    "user@example.com, 1234, code",
    "user@example.com, 123456, code",
    "user@example.com, 12a45, code"
  })
  @DisplayName("입력값이 규칙에 맞지 않으면 400과 필드 이름으로 응답한다")
  void confirm_invalidField_returns400(String email, String code, String field) throws Exception {
    confirm(email, code)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON_INVALID_INPUT"))
        .andExpect(jsonPath("$.data[0].field").value(field));
  }

  /** 1분을 기다리지 않고 다시 보낼 수 있게 한다. */
  private void unlockResend() {
    redisTemplate.delete("email-verification:resend-lock:" + EMAIL);
  }

  private String sentCode() {
    ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
    then(verificationMailSender).should(atLeastOnce()).send(eq(EMAIL), code.capture(), any());
    return code.getValue();
  }

  private ResultActions send(String email) throws Exception {
    return postJson(SEND_URI, "{\"email\":\"%s\"}".formatted(email));
  }

  private ResultActions confirm(String email, String code) throws Exception {
    return postJson(CONFIRM_URI, "{\"email\":\"%s\",\"code\":\"%s\"}".formatted(email, code));
  }

  private ResultActions postJson(String uri, String body) throws Exception {
    return mockMvc.perform(post(uri).contentType(MediaType.APPLICATION_JSON).content(body));
  }
}
