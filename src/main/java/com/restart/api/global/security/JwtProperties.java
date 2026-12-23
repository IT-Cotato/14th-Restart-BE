package com.restart.api.global.security;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** JWT 설정. HS256은 256비트 이상의 키가 필요하므로 서명 키가 32자보다 짧으면 기동에 실패시킨다. */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
    @NotNull @Size(min = 32) String secret, @NotNull Duration accessTokenExpiration) {}
