# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 프로젝트 개요

리스타트(restart-api): 소상공인 폐업 통합 관리 플랫폼의 백엔드 API다. 폐업을 준비하는 소상공인이 지원사업 정보와 폐업 일정을 한곳에서 확인하고 관리하도록 돕는다. 기능 범위와 우선순위는 기획 진행에 따라 바뀌므로 이 문서에 적지 않는다.

## 기술 스택

- Java 25 (Gradle toolchain), Spring Boot 4.1.2, Gradle 9.8.2 (wrapper). Gradle 데몬도 JDK 25로 실행된다 (`gradle/gradle-daemon-jvm.properties`)
- Spring Web MVC, Data JPA, Validation, Actuator, Security, Data Redis, Lombok
- QueryDSL: 원본(`com.querydsl`)이 아니라 OpenFeign 포크(`io.github.openfeign.querydsl`, BOM으로 버전 관리)를 쓴다. Java 패키지명은 `com.querydsl.*`로 같다
- springdoc-openapi 3.x (Swagger UI), Jackson 3 (`tools.jackson.*`)
- MySQL 8.4 + Flyway (`flyway-mysql`): 스키마 변경은 Flyway 마이그레이션으로만 한다 (`src/main/resources/db/migration`, 파일명 `V{yyyyMMddHHmm}__{설명}.sql`)
- 설정 파일은 `application.yaml` (properties 아님). 프로필은 공통 + `local` + `prod`
- 기본 패키지: `com.restart.api`

## 명령어

```bash
./gradlew build                 # 컴파일 + 테스트 (Docker 필요)
./gradlew test                  # 전체 테스트
./gradlew test --tests 'com.restart.api.RestartApiApplicationTests'            # 단일 테스트 클래스
./gradlew test --tests 'com.restart.api.RestartApiApplicationTests.contextLoads' # 단일 테스트 메서드
./gradlew spotlessApply         # 전체 Java 포맷 적용 (spotlessCheck 는 CI에서 검사)
docker compose up -d            # 로컬 MySQL/Redis 실행 (.env.example 을 .env 로 복사해서 사용)
./gradlew bootRun               # local 프로필로 실행 (compose 의 MySQL/Redis 에 접속)
./gradlew bootTestRun           # Testcontainers로 MySQL/Redis를 띄워서 local 프로필로 실행 (TestRestartApiApplication)
```

## 테스트 구조

- `@SpringBootTest` 테스트는 `@Import(TestcontainersConfiguration.class)`로 MySQL(`mysql:8.4`), Redis(`redis:7.4-alpine`) 컨테이너를 `@ServiceConnection`으로 주입받는다. **Docker가 실행 중이어야** 이 테스트와 `bootTestRun`이 동작한다.
- Service는 Mockito 단위 테스트, Repository와 API는 Testcontainers 통합 테스트로 작성한다. H2는 쓰지 않는다.
- 웹 계층만 볼 때는 `@WebMvcTest`(`org.springframework.boot.webmvc.test.autoconfigure`)를 쓴다. `SecurityConfig` 등 `@Configuration`은 슬라이스에 포함되지 않으므로 필요하면 `@Import`한다. 예: `SecurityConfigTest`
- 날짜 의존 로직은 `Clock` 빈을 주입받아 쓰고, 테스트에서는 고정 `Clock`을 넣는다.
- 테스트 메서드명은 영어로 `대상_상황_결과`(각 부분은 camelCase) 형식으로 쓰고, 한글 설명은 `@DisplayName`에 적는다. 예: `handle_unsupportedMethod_returns405()`

## 협업 규칙 요약

전체 규칙은 `docs/convention.md`에 있다. 규칙이 바뀌면 이 문서를 PR로 수정한다. 코드를 쓸 때 자주 필요한 것만 요약한다.

- **브랜치:** `develop`이 기본 브랜치. `<type>/#<이슈번호>-<설명>` (`feature`, `fix`, `refactor`, `chore`, `docs`는 `develop`에서, `hotfix`는 `main`에서). `main`/`develop` 직접 push 금지
- **커밋:** `type: 제목 (#이슈번호)` (type 영문 소문자, 제목 한글 50자 이내, 마침표 없음). type은 `feat`, `fix`, `refactor`, `test`, `docs`, `style`, `chore`, `ci`, `perf`, `hotfix`
- **PR:** 제목 `type: 제목`, 본문은 `.github/pull_request_template.md`, `Closes #이슈번호`. feature -> develop은 Squash merge, develop -> main은 Merge commit. 작성자가 병합(develop -> main은 BE 파트장)
- **리뷰:** 사람 승인은 필수가 아니다. CodeRabbit 코멘트를 모두 처리하고, 코드를 작성한 세션과 분리된 새 세션이나 서브 에이전트에서 `/review-be` 등으로 자체 리뷰한 뒤 병합한다. P1~P3를 모두 검토하고, 반영하지 않은 P1, P2의 이유는 PR 본문에 남긴다
- **공통 영역**(`global/`, Entity, Flyway, API Spec) 변경은 PR에 `shared-change` 라벨을 붙인다. 영향이 큰 변경은 시작 전에 디스코드에 미리 알리고, 별도 PR은 권장이다 (기준은 `docs/convention.md`)
- **포맷:** Google Java Style(Spotless). 컴파일 시 `core.hooksPath`가 `.githooks`로 설정되고, pre-commit 훅이 스테이징된 Java 파일만 포맷한다. 같은 파일에 스테이징 안 된 변경이 섞여 있으면 훅이 커밋을 멈춘다
- **코드:** 도메인형 패키지(`domain/{도메인}/{controller,service,repository,entity,dto/request,dto/response,exception}`). 응답은 `ApiResponse<T>`, 예외는 도메인별 `ErrorCode` enum + `BusinessException`. DTO는 `record`, Entity는 `@Setter` 금지 + `BaseEntity` 상속
- **API:** `/api/v1` + kebab-case 복수형, ID는 리소스 전체 이름 + Id(`supportProgramId`), 값이 없으면 `null`, 빈 목록은 `[]`
- **문서:** 설계 결정은 `docs/adr/`, 구현 전 설계는 `docs/design/`, DB 변경 시 `docs/erd.md`
