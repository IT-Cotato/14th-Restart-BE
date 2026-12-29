package com.restart.api.domain.auth.repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

/** 이메일 인증번호와 인증 완료 기록을 Redis에 저장한다. */
@Repository
@RequiredArgsConstructor
public class EmailVerificationRepository {

  private static final String CODE_KEY_PREFIX = "email-verification:code:";
  private static final String RESEND_LOCK_KEY_PREFIX = "email-verification:resend-lock:";
  private static final String SEND_COUNT_KEY_PREFIX = "email-verification:send-count:";
  private static final String VERIFIED_KEY_PREFIX = "email-verification:verified:";

  private static final Duration SEND_COUNT_WINDOW = Duration.ofDays(1);

  /** 만료 시간이 없는 번호나 횟수가 남지 않도록 저장과 만료 설정을 한 번에 한다. */
  private static final RedisScript<Long> SAVE_CODE =
      RedisScript.of(
          """
          redis.call('HSET', KEYS[1], 'code', ARGV[1], 'attempts', 0)
          redis.call('PEXPIRE', KEYS[1], ARGV[2])
          local count = redis.call('INCR', KEYS[2])
          if count == 1 then
            redis.call('PEXPIRE', KEYS[2], ARGV[3])
          end
          return count
          """,
          Long.class);

  /** 동시에 여러 번 입력해도 횟수 제한을 넘지 못하도록 비교와 횟수 증가를 한 번에 한다. */
  private static final RedisScript<String> VERIFY =
      RedisScript.of(
          """
          local code = redis.call('HGET', KEYS[1], 'code')
          if not code then
            return 'EXPIRED'
          end
          if code == ARGV[1] then
            redis.call('DEL', KEYS[1])
            redis.call('SET', KEYS[2], '1', 'PX', ARGV[3])
            return 'VERIFIED'
          end
          if redis.call('HINCRBY', KEYS[1], 'attempts', 1) >= tonumber(ARGV[2]) then
            redis.call('DEL', KEYS[1])
            return 'EXPIRED'
          end
          return 'MISMATCH'
          """,
          String.class);

  private final StringRedisTemplate redisTemplate;

  /** 이미 잠겨 있으면 false를 돌려준다. */
  public boolean lockResend(String email, Duration interval) {
    return Boolean.TRUE.equals(
        redisTemplate.opsForValue().setIfAbsent(RESEND_LOCK_KEY_PREFIX + email, "1", interval));
  }

  public void unlockResend(String email) {
    redisTemplate.delete(RESEND_LOCK_KEY_PREFIX + email);
  }

  /** 첫 발송부터 24시간 동안 보낸 횟수. */
  public int countDailySends(String email) {
    return Optional.ofNullable(redisTemplate.opsForValue().get(SEND_COUNT_KEY_PREFIX + email))
        .map(Integer::parseInt)
        .orElse(0);
  }

  /** 이전 번호와 틀린 횟수를 덮어쓰고 발송 횟수를 늘린다. */
  public void saveCode(String email, String code, Duration expiration) {
    redisTemplate.execute(
        SAVE_CODE,
        List.of(CODE_KEY_PREFIX + email, SEND_COUNT_KEY_PREFIX + email),
        code,
        String.valueOf(expiration.toMillis()),
        String.valueOf(SEND_COUNT_WINDOW.toMillis()));
  }

  /** 맞으면 번호를 지우고 인증 완료를 기록한다. */
  public VerificationResult verify(
      String email, String code, int maxAttempts, Duration verifiedExpiration) {
    String result =
        redisTemplate.execute(
            VERIFY,
            List.of(CODE_KEY_PREFIX + email, VERIFIED_KEY_PREFIX + email),
            code,
            String.valueOf(maxAttempts),
            String.valueOf(verifiedExpiration.toMillis()));
    return VerificationResult.valueOf(result);
  }
}
