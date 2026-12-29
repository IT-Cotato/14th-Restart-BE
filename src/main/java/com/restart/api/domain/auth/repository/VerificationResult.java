package com.restart.api.domain.auth.repository;

public enum VerificationResult {
  VERIFIED,
  MISMATCH,
  /** 만료, 재발송, 입력 횟수 초과로 쓸 수 있는 번호가 없다. */
  EXPIRED
}
