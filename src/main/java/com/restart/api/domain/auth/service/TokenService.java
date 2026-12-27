package com.restart.api.domain.auth.service;

import com.restart.api.domain.auth.repository.RefreshTokenRepository;
import com.restart.api.domain.user.entity.User;
import com.restart.api.global.exception.BusinessException;
import com.restart.api.global.exception.CommonErrorCode;
import com.restart.api.global.security.JwtTokenProvider;
import java.security.SecureRandom;
import java.util.Base64;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(RefreshTokenProperties.class)
public class TokenService {

  private static final int REFRESH_TOKEN_BYTES = 32;

  private final JwtTokenProvider jwtTokenProvider;
  private final RefreshTokenRepository refreshTokenRepository;
  private final RefreshTokenProperties properties;
  private final SecureRandom secureRandom = new SecureRandom();

  /** 로그인할 때마다 새 Refresh Token을 저장하므로 다른 기기의 로그인은 유지된다. */
  public IssuedTokens issue(User user) {
    String refreshToken = generateRefreshToken();
    refreshTokenRepository.save(refreshToken, user.getId(), properties.expiration());
    String accessToken = jwtTokenProvider.createAccessToken(user.getId(), user.getRole().name());
    return new IssuedTokens(accessToken, refreshToken);
  }

  /** Refresh Token을 폐기하고 주인의 회원 ID를 돌려준다. 만료, 폐기, 위조된 토큰은 구분하지 않는다. */
  public Long consumeRefreshToken(String refreshToken) {
    return refreshTokenRepository
        .findUserIdAndDelete(refreshToken)
        .orElseThrow(() -> new BusinessException(CommonErrorCode.AUTH_INVALID_TOKEN));
  }

  public void revokeRefreshToken(String refreshToken) {
    refreshTokenRepository.delete(refreshToken);
  }

  /** Refresh Token은 Redis에서 확인하므로 JWT가 아닌 임의 값을 쓴다. Access Token으로 잘못 쓰일 일도 없다. */
  private String generateRefreshToken() {
    byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
