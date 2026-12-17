package com.restart.api.global.config;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * CORS 허용 Origin. Refresh Token 쿠키를 주고받으려면 allowCredentials가 필요하고, 그때는 와일드카드(*)를 쓸 수 없으므로 Origin을
 * 명시한다.
 */
@Validated
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(@NotEmpty List<String> allowedOrigins) {

  public CorsProperties {
    allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
  }
}
