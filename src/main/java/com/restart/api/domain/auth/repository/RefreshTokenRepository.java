package com.restart.api.domain.auth.repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

/** Refresh Token을 Redis에 저장한다. Redis가 유출돼도 토큰을 쓸 수 없도록 원문 대신 해시를 키로 쓴다. */
@Repository
@RequiredArgsConstructor
public class RefreshTokenRepository {

  private static final String KEY_PREFIX = "refresh-token:";

  private final StringRedisTemplate redisTemplate;

  public void save(String refreshToken, Long userId, Duration expiration) {
    redisTemplate.opsForValue().set(key(refreshToken), String.valueOf(userId), expiration);
  }

  /** 조회와 삭제를 한 번에 한다(GETDEL). 같은 토큰으로 동시에 재발급해도 하나만 성공한다. */
  public Optional<Long> findUserIdAndDelete(String refreshToken) {
    return Optional.ofNullable(redisTemplate.opsForValue().getAndDelete(key(refreshToken)))
        .map(Long::valueOf);
  }

  public void delete(String refreshToken) {
    redisTemplate.delete(key(refreshToken));
  }

  private static String key(String refreshToken) {
    try {
      byte[] hash =
          MessageDigest.getInstance("SHA-256")
              .digest(refreshToken.getBytes(StandardCharsets.UTF_8));
      return KEY_PREFIX + HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256을 지원하지 않는 JVM", e);
    }
  }
}
