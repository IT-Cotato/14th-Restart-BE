package com.restart.api.domain.auth.service;

import com.restart.api.domain.auth.dto.request.LoginRequest;
import com.restart.api.domain.auth.dto.request.SignupRequest;
import com.restart.api.domain.auth.dto.response.SignupResponse;
import com.restart.api.domain.auth.exception.AuthErrorCode;
import com.restart.api.domain.user.entity.User;
import com.restart.api.domain.user.entity.UserAgreement;
import com.restart.api.domain.user.exception.UserErrorCode;
import com.restart.api.domain.user.repository.UserAgreementRepository;
import com.restart.api.domain.user.repository.UserRepository;
import com.restart.api.global.exception.BusinessException;
import com.restart.api.global.exception.CommonErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuthService {

  private final UserRepository userRepository;
  private final UserAgreementRepository userAgreementRepository;
  private final PasswordEncoder passwordEncoder;
  private final TokenService tokenService;
  private final Clock clock;
  private final String dummyPasswordHash;

  public AuthService(
      UserRepository userRepository,
      UserAgreementRepository userAgreementRepository,
      PasswordEncoder passwordEncoder,
      TokenService tokenService,
      Clock clock) {
    this.userRepository = userRepository;
    this.userAgreementRepository = userAgreementRepository;
    this.passwordEncoder = passwordEncoder;
    this.tokenService = tokenService;
    this.clock = clock;
    this.dummyPasswordHash = passwordEncoder.encode("dummy");
  }

  @Transactional
  public SignupResponse signup(SignupRequest request) {
    String email = normalizeEmail(request.email());
    if (userRepository.existsByEmail(email)) {
      throw new BusinessException(UserErrorCode.USER_EMAIL_DUPLICATED);
    }
    User user =
        saveUser(
            User.createWithEmail(
                email,
                passwordEncoder.encode(request.password()),
                request.name(),
                request.birthDate()));

    Instant agreedAt = clock.instant();
    userAgreementRepository.saveAll(
        request.agreements().stream()
            .map(agreement ->
                UserAgreement.create(user, agreement.type(), agreement.version(), agreedAt))
            .toList());
    return SignupResponse.from(user);
  }

  /** BCrypt 비교가 오래 걸리므로 그동안 DB 커넥션을 잡지 않도록 트랜잭션을 걸지 않는다. */
  public IssuedTokens login(LoginRequest request) {
    Optional<User> user = userRepository.findByEmail(normalizeEmail(request.email()));
    // 회원이 없어도 비교를 해서 응답 시간으로 가입 여부를 알 수 없게 한다
    String passwordHash = user.map(User::getPassword).orElse(dummyPasswordHash);
    boolean matched = passwordEncoder.matches(request.password(), passwordHash);
    if (user.isEmpty() || user.get().getPassword() == null || !matched) {
      throw new BusinessException(AuthErrorCode.AUTH_LOGIN_FAILED);
    }
    return tokenService.issue(user.get());
  }

  /** 권한이 바뀌었을 수 있으므로 회원을 다시 조회해 토큰을 발급한다. */
  public IssuedTokens reissue(@Nullable String refreshToken) {
    if (!StringUtils.hasText(refreshToken)) {
      throw new BusinessException(CommonErrorCode.AUTH_UNAUTHORIZED);
    }
    Long userId = tokenService.consumeRefreshToken(refreshToken);
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new BusinessException(CommonErrorCode.AUTH_INVALID_TOKEN));
    return tokenService.issue(user);
  }

  /** 이미 로그아웃한 상태여도 성공으로 처리한다. */
  public void logout(@Nullable String refreshToken) {
    if (StringUtils.hasText(refreshToken)) {
      tokenService.revokeRefreshToken(refreshToken);
    }
  }

  /** 중복 확인과 저장 사이에 같은 이메일이 먼저 가입하면 unique 제약에 걸린다. */
  private User saveUser(User user) {
    try {
      return userRepository.saveAndFlush(user);
    } catch (DataIntegrityViolationException e) {
      throw new BusinessException(UserErrorCode.USER_EMAIL_DUPLICATED);
    }
  }

  private static String normalizeEmail(String email) {
    return email.toLowerCase(Locale.ROOT);
  }
}
