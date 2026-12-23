package com.restart.api.domain.user.entity;

import com.restart.api.global.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 약관 동의 기록. 약관이 개정되면 기존 기록을 고치지 않고 새 버전으로 추가한다. */
@Getter
@Entity
@Table(name = "user_agreement")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAgreement extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(nullable = false, length = 50)
  private AgreementType type;

  @Column(nullable = false, length = 20)
  private String version;

  @Column(nullable = false)
  private Instant agreedAt;

  private UserAgreement(User user, AgreementType type, String version, Instant agreedAt) {
    this.user = user;
    this.type = type;
    this.version = version;
    this.agreedAt = agreedAt;
  }

  public static UserAgreement create(
      User user, AgreementType type, String version, Instant agreedAt) {
    return new UserAgreement(user, type, version, agreedAt);
  }
}
