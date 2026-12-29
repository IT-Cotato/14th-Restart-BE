package com.restart.api.domain.auth.controller;

import com.restart.api.domain.auth.dto.request.LoginRequest;
import com.restart.api.domain.auth.dto.request.SignupRequest;
import com.restart.api.domain.auth.dto.response.LoginResponse;
import com.restart.api.domain.auth.dto.response.SignupResponse;
import com.restart.api.domain.auth.service.AuthService;
import com.restart.api.domain.auth.service.IssuedTokens;
import com.restart.api.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "auth", description = "이메일 인증, 회원가입, 로그인, 토큰 재발급, 로그아웃")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;
  private final RefreshTokenCookieFactory refreshTokenCookieFactory;

  @Operation(
      summary = "이메일 회원가입",
      description = "토큰은 발급하지 않는다. 이미 가입된 이메일이면 409 USER_EMAIL_DUPLICATED로 응답한다.")
  @PostMapping("/signup")
  @ResponseStatus(HttpStatus.CREATED)
  public ApiResponse<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
    return ApiResponse.success(authService.signup(request));
  }

  @Operation(
      summary = "이메일 로그인",
      description =
          "Access Token은 Body로, Refresh Token은 HttpOnly 쿠키(refreshToken)로 보낸다. "
              + "가입되지 않은 이메일과 틀린 비밀번호는 모두 401 AUTH_LOGIN_FAILED로 응답한다.")
  @PostMapping("/login")
  public ResponseEntity<ApiResponse<LoginResponse>> login(
      @Valid @RequestBody LoginRequest request) {
    return tokenResponse(authService.login(request));
  }

  @Operation(
      summary = "토큰 재발급",
      description =
          "refreshToken 쿠키로 Access Token과 Refresh Token을 새로 발급하고 기존 Refresh Token은 폐기한다. "
              + "쿠키가 없으면 401 AUTH_UNAUTHORIZED, 만료되거나 폐기된 토큰이면 401 AUTH_INVALID_TOKEN으로 응답한다.")
  @PostMapping("/reissue")
  public ResponseEntity<ApiResponse<LoginResponse>> reissue(
      @Parameter(hidden = true)
          @CookieValue(name = RefreshTokenCookieFactory.COOKIE_NAME, required = false)
          String refreshToken) {
    return tokenResponse(authService.reissue(refreshToken));
  }

  @Operation(
      summary = "로그아웃",
      description = "현재 기기의 Refresh Token을 폐기하고 쿠키를 만료시킨다. 이미 로그아웃한 상태여도 200으로 응답한다.")
  @PostMapping("/logout")
  public ResponseEntity<ApiResponse<Void>> logout(
      @Parameter(hidden = true)
          @CookieValue(name = RefreshTokenCookieFactory.COOKIE_NAME, required = false)
          String refreshToken) {
    authService.logout(refreshToken);
    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, refreshTokenCookieFactory.expire().toString())
        .body(ApiResponse.emptySuccess());
  }

  private ResponseEntity<ApiResponse<LoginResponse>> tokenResponse(IssuedTokens tokens) {
    return ResponseEntity.ok()
        .header(
            HttpHeaders.SET_COOKIE,
            refreshTokenCookieFactory.create(tokens.refreshToken()).toString())
        .body(ApiResponse.success(new LoginResponse(tokens.accessToken())));
  }
}
