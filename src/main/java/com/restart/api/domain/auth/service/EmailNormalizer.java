package com.restart.api.domain.auth.service;

import java.util.Locale;

/** 가입, 로그인, 이메일 인증이 대소문자만 다른 이메일을 같은 이메일로 다루게 한다. */
final class EmailNormalizer {

  private EmailNormalizer() {}

  static String normalize(String email) {
    return email.toLowerCase(Locale.ROOT);
  }
}
