package com.restart.api.infra.mail;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** 메일 발송 계정. Spring Boot는 이 값이 비어도 기동하므로, 발송 시점이 아니라 기동할 때 실패시킨다. */
@Validated
@ConfigurationProperties(prefix = "spring.mail")
public record MailAccountProperties(@NotBlank String username, @NotBlank String password) {}
