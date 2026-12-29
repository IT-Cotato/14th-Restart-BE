package com.restart.api.domain.auth.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.restart.api.TestcontainersConfiguration;
import java.time.Duration;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class EmailVerificationRepositoryTest {

  private static final String EMAIL = "user@example.com";
  private static final String CODE = "01234";
  private static final String WRONG_CODE = "99999";
  private static final int MAX_ATTEMPTS = 5;
  private static final int REQUESTS = 20;

  @Autowired private EmailVerificationRepository emailVerificationRepository;
  @Autowired private StringRedisTemplate redisTemplate;

  @AfterEach
  void deleteKeys() {
    redisTemplate.delete(redisTemplate.keys("email-verification:*"));
  }

  @Test
  @DisplayName("맞는 번호는 한 번만 통과하고 인증 완료를 만료 시간과 함께 기록한다")
  void verify_correctCode_succeedsOnceAndRecordsVerified() {
    save(CODE);

    assertThat(verify(CODE)).isEqualTo(VerificationResult.VERIFIED);
    assertThat(redisTemplate.getExpire("email-verification:verified:" + EMAIL))
        .isBetween(1L, 1800L);
    assertThat(verify(CODE)).isEqualTo(VerificationResult.EXPIRED);
  }

  @Test
  @DisplayName("4번까지는 불일치, 5번째 틀리면 맞는 번호도 쓸 수 없다")
  void verify_fifthWrongCode_expiresCode() {
    save(CODE);

    for (int i = 1; i < MAX_ATTEMPTS; i++) {
      assertThat(verify(WRONG_CODE)).isEqualTo(VerificationResult.MISMATCH);
    }
    assertThat(verify(WRONG_CODE)).isEqualTo(VerificationResult.EXPIRED);
    assertThat(verify(CODE)).isEqualTo(VerificationResult.EXPIRED);
  }

  @Test
  @DisplayName("다시 저장하면 이전 번호는 쓸 수 없고 틀린 횟수가 초기화된다")
  void saveCode_resend_replacesCodeAndResetsAttempts() {
    save(WRONG_CODE);
    for (int i = 1; i < MAX_ATTEMPTS; i++) {
      verify("00000");
    }
    save(CODE);

    assertThat(verify(WRONG_CODE)).isEqualTo(VerificationResult.MISMATCH);
    assertThat(verify(CODE)).isEqualTo(VerificationResult.VERIFIED);
  }

  @Test
  @DisplayName("번호를 저장할 때마다 발송 횟수를 세고, 만료 시간은 첫 발송 때만 정한다")
  void countDailySends_afterSaves_returnsCountWithExpiration() {
    String countKey = "email-verification:send-count:" + EMAIL;
    assertThat(emailVerificationRepository.countDailySends(EMAIL)).isZero();
    save(CODE);
    assertThat(redisTemplate.getExpire(countKey)).isBetween(86_000L, 86_400L);
    redisTemplate.expire(countKey, Duration.ofHours(1));
    save(CODE);

    assertThat(emailVerificationRepository.countDailySends(EMAIL)).isEqualTo(2);
    assertThat(redisTemplate.getExpire(countKey)).isBetween(1L, 3600L);
  }

  @Test
  @DisplayName("유효 시간이 지나면 맞는 번호도 쓸 수 없다")
  void verify_afterExpiration_returnsExpired() throws Exception {
    emailVerificationRepository.saveCode(EMAIL, CODE, Duration.ofMillis(100));
    Thread.sleep(300);

    assertThat(verify(CODE)).isEqualTo(VerificationResult.EXPIRED);
  }

  @Test
  @DisplayName("동시에 틀려도 불일치 응답은 제한 횟수보다 적다")
  void verify_concurrentWrongCodes_respectsMaxAttempts() throws Exception {
    save(CODE);
    CountDownLatch start = new CountDownLatch(1);
    Callable<VerificationResult> request =
        () -> {
          start.await();
          return verify(WRONG_CODE);
        };

    int mismatched = 0;
    try (ExecutorService executor = Executors.newFixedThreadPool(REQUESTS)) {
      var results = Collections.nCopies(REQUESTS, request).stream().map(executor::submit).toList();
      start.countDown();
      for (Future<VerificationResult> result : results) {
        if (result.get() == VerificationResult.MISMATCH) {
          mismatched++;
        }
      }
    }

    assertThat(mismatched).isEqualTo(MAX_ATTEMPTS - 1);
  }

  private void save(String code) {
    emailVerificationRepository.saveCode(EMAIL, code, Duration.ofMinutes(10));
  }

  private VerificationResult verify(String code) {
    return emailVerificationRepository.verify(EMAIL, code, MAX_ATTEMPTS, Duration.ofMinutes(30));
  }
}
