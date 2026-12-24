package com.restart.api.domain.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.restart.api.TestcontainersConfiguration;
import com.restart.api.domain.user.entity.User;
import com.restart.api.domain.user.repository.UserAgreementRepository;
import com.restart.api.domain.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTest {

  private static final String EMAIL = "user@example.com";
  private static final String PASSWORD = "password1!";
  private static final String AGREEMENTS = "[{\"type\":\"PRIVACY_POLICY\",\"version\":\"1.0\"}]";
  private static final String REFRESH_TOKEN_KEYS = "refresh-token:*";

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private UserAgreementRepository userAgreementRepository;
  @Autowired private StringRedisTemplate redisTemplate;

  @AfterEach
  void deleteRefreshTokens() {
    redisTemplate.delete(redisTemplate.keys(REFRESH_TOKEN_KEYS));
  }

  @Test
  @DisplayName("가입하면 201로 응답하고 회원과 약관 동의를 저장한다")
  void signup_validRequest_returns201AndSaves() throws Exception {
    signup("User@Example.com", PASSWORD, "1980-01-01", AGREEMENTS)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.userId").isNumber())
        .andExpect(jsonPath("$.data.email").value(EMAIL));

    User user = userRepository.findByEmail(EMAIL).orElseThrow();
    assertThat(user.getPassword()).startsWith("$2").doesNotContain(PASSWORD);
    assertThat(userAgreementRepository.findAll()).hasSize(1);
  }

  @Test
  @DisplayName("이미 가입된 이메일은 대소문자가 달라도 409로 응답한다")
  void signup_duplicateEmail_returns409() throws Exception {
    signup(EMAIL, PASSWORD, "1980-01-01", AGREEMENTS).andExpect(status().isCreated());

    signup("USER@example.com", PASSWORD, "1980-01-01", AGREEMENTS)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("USER_EMAIL_DUPLICATED"));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      textBlock =
          """
          이메일 형식 오류 | not-email | password1! | 1980-01-01 | 1.0 | email
          비밀번호 7자 | a@example.com | passw1! | 1980-01-01 | 1.0 | password
          특수문자 없음 | a@example.com | password12 | 1980-01-01 | 1.0 | password
          숫자 없음 | a@example.com | password!! | 1980-01-01 | 1.0 | password
          한글 포함 | a@example.com | password1!가 | 1980-01-01 | 1.0 | password
          미래 생년월일 | a@example.com | password1! | 2999-01-01 | 1.0 | birthDate
          1900년 이전 생년월일 | a@example.com | password1! | 1899-12-31 | 1.0 | birthDate
          기원전 생년월일 | a@example.com | password1! | -0001-01-01 | 1.0 | birthDate
          지난 약관 버전 | a@example.com | password1! | 1980-01-01 | 0.9 | agreements
          """)
  @DisplayName("입력값이 규칙에 맞지 않으면 400과 필드 이름으로 응답한다")
  void signup_invalidField_returns400(
      String name, String email, String password, String birthDate, String version, String field)
      throws Exception {
    signup(email, password, birthDate, AGREEMENTS.replace("1.0", version))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON_INVALID_INPUT"))
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].field").value(field));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "[]",
        "null",
        "[null]",
        "[{\"type\":\"UNKNOWN\",\"version\":\"1.0\"}]",
        "[{\"type\":\"PRIVACY_POLICY\",\"version\":\"1.0\"},{\"type\":\"PRIVACY_POLICY\",\"version\":\"1.0\"}]"
      })
  @DisplayName("필수 약관이 없거나 항목이 잘못되면 400으로 응답한다")
  void signup_invalidAgreements_returns400(String agreements) throws Exception {
    signup(EMAIL, PASSWORD, "1980-01-01", agreements)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON_INVALID_INPUT"));
  }

  @Test
  @DisplayName("생년월일은 1900년 1월 1일부터 허용한다")
  void signup_birthDate19000101_returns201() throws Exception {
    signup(EMAIL, PASSWORD, "1900-01-01", AGREEMENTS).andExpect(status().isCreated());
  }

  @Test
  @DisplayName("비밀번호는 64자까지 허용하고 65자는 거부한다")
  void signup_passwordLengthBoundary_acceptsUpTo64() throws Exception {
    String password64 = "a1!" + "x".repeat(61);

    signup("b@example.com", password64 + "x", "1980-01-01", AGREEMENTS)
        .andExpect(status().isBadRequest());
    signup(EMAIL, password64, "1980-01-01", AGREEMENTS).andExpect(status().isCreated());
    login(EMAIL, password64).andExpect(status().isOk());
  }

  @Test
  @DisplayName("로그인하면 쓸 수 있는 Access Token과 Refresh Token 쿠키를 받는다")
  void login_validCredentials_returnsUsableTokens() throws Exception {
    signup(EMAIL, PASSWORD, "1980-01-01", AGREEMENTS);

    MvcResult result =
        login("USER@example.com", PASSWORD)
            .andExpect(status().isOk())
            .andExpect(cookie().httpOnly("refreshToken", true))
            .andExpect(cookie().secure("refreshToken", true))
            .andExpect(cookie().path("refreshToken", "/api/v1/auth"))
            .andExpect(cookie().maxAge("refreshToken", 1209600))
            .andExpect(cookie().sameSite("refreshToken", "Lax"))
            .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
            .andReturn();

    String accessToken =
        JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
    // 인증을 통과하면 401이 아니라 없는 주소에 대한 404가 나온다
    mockMvc
        .perform(
            get("/api/v1/not-exists").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Refresh Token은 원문 없이 Redis에 14일 동안 저장되고 기기마다 따로 유지된다")
  void login_twice_storesHashedTokensWithTtl() throws Exception {
    signup(EMAIL, PASSWORD, "1980-01-01", AGREEMENTS);
    String userId = String.valueOf(userRepository.findByEmail(EMAIL).orElseThrow().getId());

    String refreshToken =
        login(EMAIL, PASSWORD).andReturn().getResponse().getCookie("refreshToken").getValue();
    login(EMAIL, PASSWORD);

    Set<String> keys = redisTemplate.keys(REFRESH_TOKEN_KEYS);
    assertThat(keys).hasSize(2).noneMatch(key -> key.contains(refreshToken));
    assertThat(keys)
        .allSatisfy(key -> {
          assertThat(redisTemplate.opsForValue().get(key)).isEqualTo(userId);
          assertThat(redisTemplate.getExpire(key))
              .isBetween(Duration.ofDays(14).toSeconds() - 60, Duration.ofDays(14).toSeconds());
        });
  }

  @Test
  @DisplayName("없는 이메일과 틀린 비밀번호는 같은 응답을 받는다")
  void login_unknownEmailOrWrongPassword_returnsSameResponse() throws Exception {
    signup(EMAIL, PASSWORD, "1980-01-01", AGREEMENTS);

    String unknownEmail = failedLoginBody("none@example.com", PASSWORD);
    assertThat(failedLoginBody(EMAIL, "wrong-password")).isEqualTo(unknownEmail);
    // BCrypt 한도(72바이트)를 넘는 입력도 서버 오류가 아니라 로그인 실패여야 한다
    assertThat(failedLoginBody(EMAIL, "x".repeat(100))).isEqualTo(unknownEmail);
  }

  @Test
  @DisplayName("재발급하면 새 토큰을 받고 기존 Refresh Token은 다시 쓸 수 없다")
  void reissue_validToken_rotatesRefreshToken() throws Exception {
    Cookie oldCookie = signupAndLogin();

    MvcResult result =
        mockMvc
            // FE가 만료된 Access Token을 함께 보내도 재발급은 되어야 한다
            .perform(
                post("/api/v1/auth/reissue")
                    .cookie(oldCookie)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer expired-or-broken"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(cookie().httpOnly("refreshToken", true))
            .andExpect(cookie().maxAge("refreshToken", 1209600))
            .andReturn();
    Cookie newCookie = result.getResponse().getCookie("refreshToken");

    assertThat(newCookie.getValue()).isNotEqualTo(oldCookie.getValue());
    assertInvalidRefreshToken(oldCookie);
    postWithCookie("/api/v1/auth/reissue", newCookie).andExpect(status().isOk());
  }

  @Test
  @DisplayName("쿠키가 없으면 재발급은 AUTH_UNAUTHORIZED로 응답한다")
  void reissue_withoutCookie_returnsUnauthorized() throws Exception {
    mockMvc
        .perform(post("/api/v1/auth/reissue"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
  }

  @Test
  @DisplayName("발급한 적 없는 토큰으로는 재발급할 수 없다")
  void reissue_unknownToken_returnsInvalidToken() throws Exception {
    assertInvalidRefreshToken(new Cookie("refreshToken", "forged"));
  }

  @Test
  @DisplayName("로그아웃하면 쿠키를 지우고 현재 기기의 토큰만 폐기한다")
  void logout_loggedInOnTwoDevices_revokesCurrentOnly() throws Exception {
    Cookie current = signupAndLogin();
    Cookie otherDevice = login(EMAIL, PASSWORD).andReturn().getResponse().getCookie("refreshToken");

    postWithCookie("/api/v1/auth/logout", current)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").value(nullValue()))
        .andExpect(cookie().value("refreshToken", ""))
        .andExpect(cookie().maxAge("refreshToken", 0))
        .andExpect(cookie().path("refreshToken", "/api/v1/auth"));

    assertInvalidRefreshToken(current);
    postWithCookie("/api/v1/auth/reissue", otherDevice).andExpect(status().isOk());
  }

  @Test
  @DisplayName("쿠키가 없거나 이미 로그아웃했어도 로그아웃은 200으로 응답한다")
  void logout_alreadyLoggedOut_returns200() throws Exception {
    mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isOk());

    Cookie cookie = signupAndLogin();
    postWithCookie("/api/v1/auth/logout", cookie).andExpect(status().isOk());
    postWithCookie("/api/v1/auth/logout", cookie).andExpect(status().isOk());
  }

  private Cookie signupAndLogin() throws Exception {
    signup(EMAIL, PASSWORD, "1980-01-01", AGREEMENTS);
    return login(EMAIL, PASSWORD).andReturn().getResponse().getCookie("refreshToken");
  }

  private void assertInvalidRefreshToken(Cookie cookie) throws Exception {
    postWithCookie("/api/v1/auth/reissue", cookie)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_INVALID_TOKEN"));
  }

  private ResultActions postWithCookie(String path, Cookie cookie) throws Exception {
    return mockMvc.perform(post(path).cookie(cookie));
  }

  private String failedLoginBody(String email, String password) throws Exception {
    return login(email, password)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_LOGIN_FAILED"))
        .andExpect(cookie().doesNotExist("refreshToken"))
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private ResultActions signup(String email, String password, String birthDate, String agreements)
      throws Exception {
    return postJson(
        "/api/v1/auth/signup",
        """
        {"email":"%s","password":"%s","name":"홍길동","birthDate":"%s","agreements":%s}
        """
            .formatted(email, password, birthDate, agreements));
  }

  private ResultActions login(String email, String password) throws Exception {
    return postJson(
        "/api/v1/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
  }

  private ResultActions postJson(String path, String body) throws Exception {
    return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }
}
