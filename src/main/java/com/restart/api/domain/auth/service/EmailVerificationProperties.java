package com.restart.api.domain.auth.service;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.email-verification")
public record EmailVerificationProperties(
    @NotNull Duration codeExpiration,
    @NotNull Duration resendInterval,
    @Positive int maxDailySends,
    @Positive int maxAttempts,
    @NotNull Duration verifiedExpiration) {}
