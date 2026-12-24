package com.restart.api.domain.auth.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.restart.api.TestcontainersConfiguration;
import java.time.Duration;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class RefreshTokenRepositoryTest {

  private static final int REQUESTS = 20;

  @Autowired private RefreshTokenRepository refreshTokenRepository;

  @Test
  @DisplayName("같은 토큰을 동시에 사용해도 한 번만 성공한다")
  void findUserIdAndDelete_concurrentRequests_succeedsOnce() throws Exception {
    refreshTokenRepository.save("concurrent-token", 1L, Duration.ofMinutes(1));
    CountDownLatch start = new CountDownLatch(1);
    Callable<Optional<Long>> request =
        () -> {
          start.await();
          return refreshTokenRepository.findUserIdAndDelete("concurrent-token");
        };

    int succeeded = 0;
    try (ExecutorService executor = Executors.newFixedThreadPool(REQUESTS)) {
      var results = Collections.nCopies(REQUESTS, request).stream().map(executor::submit).toList();
      start.countDown();
      for (Future<Optional<Long>> result : results) {
        if (result.get().isPresent()) {
          succeeded++;
        }
      }
    }

    assertThat(succeeded).isEqualTo(1);
  }
}
