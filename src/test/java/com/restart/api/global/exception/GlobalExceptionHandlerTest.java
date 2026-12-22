package com.restart.api.global.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  @DisplayName("BusinessException은 ErrorCode의 상태와 코드로 응답한다")
  void handle_businessException_respondsWithErrorCodeStatusAndCode() throws Exception {
    mockMvc
        .perform(get("/test/business"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"))
        .andExpect(jsonPath("$.message").value("접근 권한이 없습니다."))
        // 컨벤션: 값이 없는 필드도 빼지 않고 null로 내려보낸다
        .andExpect(content().string(containsString("\"data\":null")));
  }

  @Test
  @DisplayName("요청 본문 검증 실패는 필드별 오류를 data에 담는다")
  void handle_invalidRequestBody_returnsFieldErrorsInData() throws Exception {
    mockMvc
        .perform(
            post("/test/body").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON_INVALID_INPUT"))
        .andExpect(jsonPath("$.data[0].field").value("name"))
        .andExpect(jsonPath("$.data[0].reason").value("이름은 필수입니다."));
  }

  @Test
  @DisplayName("요청 파라미터 검증 실패도 필드별 오류를 data에 담는다")
  void handle_invalidRequestParam_returnsFieldErrorsInData() throws Exception {
    mockMvc
        .perform(get("/test/param").param("page", "-1"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON_INVALID_INPUT"))
        .andExpect(jsonPath("$.data[0].field").value("page"));
  }

  @Test
  @DisplayName("파라미터 타입이 맞지 않으면 400으로 응답한다")
  void handle_paramTypeMismatch_returns400() throws Exception {
    mockMvc
        .perform(get("/test/param").param("page", "abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON_INVALID_INPUT"));
  }

  @Test
  @DisplayName("지원하지 않는 메서드는 405로 응답한다")
  void handle_unsupportedMethod_returns405() throws Exception {
    mockMvc
        .perform(delete("/test/business"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("COMMON_METHOD_NOT_ALLOWED"));
  }

  @Test
  @DisplayName("쿼리 DTO의 타입 변환 실패는 내부 클래스명 대신 고정 문구로 응답한다")
  void handle_modelAttributeTypeMismatch_hidesInternalMessage() throws Exception {
    mockMvc
        .perform(get("/test/search").param("region", "FOO"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON_INVALID_INPUT"))
        .andExpect(jsonPath("$.data[0].field").value("region"))
        .andExpect(jsonPath("$.data[0].reason").value("형식이 올바르지 않습니다."));
  }

  @Test
  @DisplayName("클래스 단위 검증 실패는 field를 null로 두고 이유를 담는다")
  void handle_classLevelViolation_returnsNullFieldWithReason() throws Exception {
    mockMvc
        .perform(
            post("/test/period")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"start\":2,\"end\":1}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].field").value(nullValue()))
        .andExpect(jsonPath("$.data[0].reason").value("종료일이 시작일보다 빠릅니다."));
  }

  @Test
  @DisplayName("파라미터 제약 조건이 함께 있어도 클래스 단위 검증 실패의 field는 null이다")
  void handle_classLevelViolationWithParamConstraint_returnsNullField() throws Exception {
    mockMvc
        .perform(
            post("/test/period-with-param")
                .param("page", "0")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"start\":2,\"end\":1}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.data[0].field").value(nullValue()))
        .andExpect(jsonPath("$.data[0].reason").value("종료일이 시작일보다 빠릅니다."));
  }

  @Test
  @DisplayName("반환값 검증 실패는 서버 오류로 보고 500으로 응답한다")
  void handle_invalidReturnValue_returns500() throws Exception {
    mockMvc
        .perform(get("/test/return-value"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("COMMON_INTERNAL_ERROR"))
        .andExpect(content().string(containsString("\"data\":null")));
  }

  @Test
  @DisplayName("JSON을 받는 API에 다른 Content-Type으로 요청하면 415로 응답한다")
  void handle_unsupportedContentType_returns415() throws Exception {
    mockMvc
        .perform(post("/test/body").contentType(MediaType.TEXT_PLAIN).content("name"))
        .andExpect(status().isUnsupportedMediaType())
        .andExpect(jsonPath("$.code").value("COMMON_UNSUPPORTED_MEDIA_TYPE"));
  }

  @Test
  @DisplayName("처리하지 못한 예외는 내부 메시지를 숨기고 500으로 응답한다")
  void handle_unexpectedException_hidesMessageAndReturns500() throws Exception {
    mockMvc
        .perform(get("/test/unexpected"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("COMMON_INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value("서버에서 오류가 발생했습니다."));
  }

  @RestController
  static class TestController {

    @GetMapping("/test/business")
    void business() {
      throw new BusinessException(CommonErrorCode.AUTH_FORBIDDEN, "테스트 사유");
    }

    @PostMapping("/test/body")
    void body(@Valid @RequestBody TestRequest request) {}

    @GetMapping("/test/param")
    void param(@RequestParam @Min(0) int page) {}

    @GetMapping("/test/search")
    void search(@Valid @ModelAttribute TestSearch search) {}

    @PostMapping("/test/period")
    void period(@Valid @RequestBody TestPeriod period) {}

    @PostMapping("/test/period-with-param")
    void periodWithParam(@Valid @RequestBody TestPeriod period, @RequestParam @Min(0) int page) {}

    @NotBlank
    @GetMapping("/test/return-value")
    String returnValue() {
      return "";
    }

    @GetMapping("/test/unexpected")
    void unexpected() {
      throw new IllegalStateException("내부 구현 정보");
    }
  }

  record TestRequest(@NotBlank(message = "이름은 필수입니다.") String name) {}

  enum TestRegion {
    SEOUL
  }

  record TestSearch(TestRegion region) {}

  @ValidPeriod
  record TestPeriod(int start, int end) {}

  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = PeriodValidator.class)
  @interface ValidPeriod {

    String message() default "종료일이 시작일보다 빠릅니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
  }

  public static class PeriodValidator implements ConstraintValidator<ValidPeriod, TestPeriod> {

    @Override
    public boolean isValid(TestPeriod value, ConstraintValidatorContext context) {
      return value.start() <= value.end();
    }
  }
}
