package com.restart.api.domain.user.entity;

import com.restart.api.global.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 회원. 카카오 회원은 비밀번호가 없고 이름과 생년월일도 없을 수 있어 세 값은 null을 허용한다. */
@Getter
@Entity
@Table(name = "`user`")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String email;

  /** BCrypt 해시. 평문을 넣지 않는다. */
  @Column(length = 100)
  private String password;

  @Column(length = 50)
  private String name;

  private LocalDate birthDate;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(nullable = false, length = 20)
  private UserRole role;

  private User(String email, String password, String name, LocalDate birthDate, UserRole role) {
    this.email = email;
    this.password = password;
    this.name = name;
    this.birthDate = birthDate;
    this.role = role;
  }

  public static User createWithEmail(
      String email, String encodedPassword, String name, LocalDate birthDate) {
    return new User(email, encodedPassword, name, birthDate, UserRole.USER);
  }
}
