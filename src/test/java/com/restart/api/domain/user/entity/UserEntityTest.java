package com.restart.api.domain.user.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.restart.api.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class UserEntityTest {

  private static final Instant AGREED_AT = Instant.parse("2026-12-24T03:00:00Z");

  @Autowired private EntityManager entityManager;

  @Test
  @DisplayName("이메일 회원은 USER 권한으로 저장되고 생성 시각이 채워진다")
  void persist_emailUser_savesWithUserRole() {
    User user = newUser("user@example.com");

    entityManager.persist(user);
    entityManager.flush();
    entityManager.clear();

    User found = entityManager.find(User.class, user.getId());
    assertThat(found.getEmail()).isEqualTo("user@example.com");
    assertThat(found.getBirthDate()).isEqualTo(LocalDate.of(1980, 1, 1));
    assertThat(found.getRole()).isEqualTo(UserRole.USER);
    assertThat(found.getCreatedAt()).isNotNull();
  }

  @Test
  @DisplayName("비밀번호, 이름, 생년월일이 없는 회원도 저장된다")
  void persist_userWithoutOptionalValues_succeeds() {
    User user = User.createWithEmail("kakao@example.com", null, null, null);

    entityManager.persist(user);
    entityManager.flush();

    assertThat(user.getId()).isNotNull();
  }

  @Test
  @DisplayName("대소문자만 다른 이메일도 중복으로 거부한다")
  void persist_duplicateEmailIgnoringCase_fails() {
    entityManager.persist(newUser("user@example.com"));

    assertThatThrownBy(
            () -> {
              entityManager.persist(newUser("USER@example.com"));
              entityManager.flush();
            })
        .isInstanceOf(ConstraintViolationException.class);
  }

  @Test
  @DisplayName("약관이 개정되면 같은 항목의 새 버전 동의를 추가로 기록한다")
  void persist_newAgreementVersion_keepsBothRecords() {
    User user = newUser("user@example.com");
    entityManager.persist(user);

    entityManager.persist(agreement(user, "1.0"));
    entityManager.persist(agreement(user, "2.0"));
    entityManager.flush();
    entityManager.clear();

    assertThat(
            entityManager
                .createQuery(
                    "select a from UserAgreement a order by a.version", UserAgreement.class)
                .getResultList())
        .extracting(UserAgreement::getVersion, UserAgreement::getAgreedAt)
        .containsExactly(tuple("1.0", AGREED_AT), tuple("2.0", AGREED_AT));
  }

  @Test
  @DisplayName("같은 항목과 버전의 동의는 중복으로 기록할 수 없다")
  void persist_duplicateAgreement_fails() {
    User user = newUser("user@example.com");
    entityManager.persist(user);
    entityManager.persist(agreement(user, "1.0"));

    assertThatThrownBy(
            () -> {
              entityManager.persist(agreement(user, "1.0"));
              entityManager.flush();
            })
        .isInstanceOf(ConstraintViolationException.class);
  }

  private static User newUser(String email) {
    return User.createWithEmail(email, "encoded-password", "홍길동", LocalDate.of(1980, 1, 1));
  }

  private static UserAgreement agreement(User user, String version) {
    return UserAgreement.create(user, AgreementType.PRIVACY_POLICY, version, AGREED_AT);
  }
}
