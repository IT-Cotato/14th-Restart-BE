package com.restart.api.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.restart.api.domain.auth.dto.request.AgreementRequest;
import com.restart.api.domain.auth.dto.request.LoginRequest;
import com.restart.api.domain.auth.dto.request.SignupRequest;
import com.restart.api.domain.auth.exception.AuthErrorCode;
import com.restart.api.domain.user.entity.AgreementType;
import com.restart.api.domain.user.entity.User;
import com.restart.api.domain.user.entity.UserAgreement;
import com.restart.api.domain.user.exception.UserErrorCode;
import com.restart.api.domain.user.repository.UserAgreementRepository;
import com.restart.api.domain.user.repository.UserRepository;
import com.restart.api.global.config.ClockConfig;
import com.restart.api.global.exception.BusinessException;
import com.restart.api.global.exception.CommonErrorCode;
import com.restart.api.global.exception.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-24T03:00:00Z");
  private static final String DUMMY_HASH = "dummy-hash";

  @Mock private UserRepository userRepository;
  @Mock private UserAgreementRepository userAgreementRepository;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private TokenService tokenService;
  @Captor private ArgumentCaptor<User> userCaptor;
  @Captor private ArgumentCaptor<List<UserAgreement>> agreementsCaptor;

  private AuthService authService;

  @BeforeEach
  void setUp() {
    given(passwordEncoder.encode("dummy")).willReturn(DUMMY_HASH);
    authService =
        new AuthService(
            userRepository,
            userAgreementRepository,
            passwordEncoder,
            tokenService,
            Clock.fixed(NOW, ClockConfig.SEOUL));
  }

  @Test
  @DisplayName("가입하면 이메일은 소문자로, 비밀번호는 해시로 저장하고 동의 시각을 기록한다")
  void signup_newEmail_savesUserAndAgreements() {
    given(passwordEncoder.encode("password1!")).willReturn("hash");
    given(userRepository.saveAndFlush(any())).willAnswer(call -> call.getArgument(0));

    authService.signup(signupRequest("User@Example.com"));

    then(userRepository).should().saveAndFlush(userCaptor.capture());
    assertThat(userCaptor.getValue().getEmail()).isEqualTo("user@example.com");
    assertThat(userCaptor.getValue().getPassword()).isEqualTo("hash");
    then(userAgreementRepository).should().saveAll(agreementsCaptor.capture());
    assertThat(agreementsCaptor.getValue())
        .singleElement()
        .satisfies(agreement -> {
          assertThat(agreement.getType()).isEqualTo(AgreementType.PRIVACY_POLICY);
          assertThat(agreement.getAgreedAt()).isEqualTo(NOW);
        });
  }

  @Test
  @DisplayName("이미 가입된 이메일이면 가입할 수 없다")
  void signup_existingEmail_throwsDuplicated() {
    given(userRepository.existsByEmail("user@example.com")).willReturn(true);

    assertErrorCode(
        () -> authService.signup(signupRequest("user@example.com")),
        UserErrorCode.USER_EMAIL_DUPLICATED);
    verify(userRepository, never()).saveAndFlush(any());
  }

  @Test
  @DisplayName("동시에 가입해 unique 제약에 걸려도 중복 이메일로 응답한다")
  void signup_concurrentDuplicate_throwsDuplicated() {
    given(userRepository.saveAndFlush(any()))
        .willThrow(new DataIntegrityViolationException("uk_user_email"));

    assertErrorCode(
        () -> authService.signup(signupRequest("user@example.com")),
        UserErrorCode.USER_EMAIL_DUPLICATED);
  }

  @Test
  @DisplayName("비밀번호가 맞으면 토큰을 발급한다")
  void login_correctPassword_issuesTokens() {
    User user = user("hash");
    IssuedTokens tokens = new IssuedTokens("access", "refresh");
    given(userRepository.findByEmail("user@example.com")).willReturn(Optional.of(user));
    given(passwordEncoder.matches("password1!", "hash")).willReturn(true);
    given(tokenService.issue(user)).willReturn(tokens);

    assertThat(authService.login(new LoginRequest("USER@example.com", "password1!")))
        .isEqualTo(tokens);
  }

  @Test
  @DisplayName("비밀번호가 틀리면 로그인할 수 없다")
  void login_wrongPassword_throwsLoginFailed() {
    given(userRepository.findByEmail(anyString())).willReturn(Optional.of(user("hash")));
    given(passwordEncoder.matches("wrong", "hash")).willReturn(false);

    assertLoginFailed("wrong");
  }

  @Test
  @DisplayName("없는 이메일도 비밀번호 비교를 거쳐 같은 오류로 응답한다")
  void login_unknownEmail_comparesDummyAndThrowsLoginFailed() {
    given(userRepository.findByEmail(anyString())).willReturn(Optional.empty());

    assertLoginFailed("password1!");
    verify(passwordEncoder).matches("password1!", DUMMY_HASH);
  }

  @Test
  @DisplayName("비밀번호가 없는 회원은 더미 해시와 값이 맞아도 로그인할 수 없다")
  void login_userWithoutPassword_throwsLoginFailed() {
    given(userRepository.findByEmail(anyString())).willReturn(Optional.of(user(null)));
    given(passwordEncoder.matches("dummy", DUMMY_HASH)).willReturn(true);

    assertLoginFailed("dummy");
  }

  @Test
  @DisplayName("재발급하면 기존 토큰을 폐기하고 다시 조회한 회원으로 새 토큰을 발급한다")
  void reissue_validToken_issuesNewTokens() {
    User user = user("hash");
    IssuedTokens tokens = new IssuedTokens("access", "new-refresh");
    given(tokenService.consumeRefreshToken("refresh")).willReturn(1L);
    given(userRepository.findById(1L)).willReturn(Optional.of(user));
    given(tokenService.issue(user)).willReturn(tokens);

    assertThat(authService.reissue("refresh")).isEqualTo(tokens);
  }

  @Test
  @DisplayName("토큰의 주인이 없으면 재발급하지 않는다")
  void reissue_userNotFound_throwsInvalidToken() {
    given(tokenService.consumeRefreshToken("refresh")).willReturn(1L);
    given(userRepository.findById(1L)).willReturn(Optional.empty());

    assertErrorCode(() -> authService.reissue("refresh"), CommonErrorCode.AUTH_INVALID_TOKEN);
    verify(tokenService, never()).issue(any());
  }

  private void assertLoginFailed(String password) {
    assertErrorCode(
        () -> authService.login(new LoginRequest("user@example.com", password)),
        AuthErrorCode.AUTH_LOGIN_FAILED);
    verify(tokenService, never()).issue(any());
  }

  private static void assertErrorCode(ThrowingCallable callable, ErrorCode expected) {
    assertThatThrownBy(callable)
        .isInstanceOfSatisfying(
            BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo(expected));
  }

  private static User user(String passwordHash) {
    return User.createWithEmail("user@example.com", passwordHash, "홍길동", LocalDate.of(1980, 1, 1));
  }

  private static SignupRequest signupRequest(String email) {
    return new SignupRequest(
        email,
        "password1!",
        "홍길동",
        LocalDate.of(1980, 1, 1),
        List.of(new AgreementRequest(AgreementType.PRIVACY_POLICY, "1.0")));
  }
}
