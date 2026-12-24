package com.restart.api.domain.auth.service;

/** 로그인 결과. Refresh Token은 응답 Body가 아니라 쿠키로 보내야 해서 응답 DTO와 나눈다. */
public record IssuedTokens(String accessToken, String refreshToken) {}
