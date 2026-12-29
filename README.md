# restart-api

소상공인 폐업 통합 관리 플랫폼 **리스타트**의 백엔드 API 서버입니다.

[![CI](https://github.com/IT-Cotato/14th-Restart-BE/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/IT-Cotato/14th-Restart-BE/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/IT-Cotato/14th-Restart-BE/branch/develop/graph/badge.svg)](https://codecov.io/gh/IT-Cotato/14th-Restart-BE)

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| Language | Java 25 |
| Framework | Spring Boot 4.1, Spring Web MVC, Spring Security, Validation, Actuator |
| Database | MySQL 8.4, Flyway, Redis |
| ORM | Spring Data JPA, QueryDSL (OpenFeign 포크) |
| API 문서 | springdoc-openapi (Swagger UI) |
| Test | JUnit 5, Mockito, Testcontainers, JaCoCo |
| Build / CI | Gradle 9.8, GitHub Actions, Codecov, CodeRabbit |
| Infra | Docker |

## 시작하기

### 요구 사항

- JDK 25
- Docker (로컬 DB와 테스트에 컨테이너를 씁니다)

### 로컬 실행 (docker compose)

```bash
cp .env.example .env        # 빈칸을 모두 채웁니다
docker compose up -d        # MySQL 8.4, Redis 7.4 실행
./gradlew bootRun           # local 프로필로 실행
```

### 로컬 실행 (Testcontainers)

DB를 따로 띄우지 않고 Testcontainers로 MySQL과 Redis를 띄워서 실행합니다.

```bash
./gradlew bootTestRun
```

IDE에서는 `src/test/java/com/restart/api/TestRestartApiApplication`을 실행해도 됩니다.

### 빌드와 테스트

```bash
./gradlew build           # 컴파일 + 포맷 검사(spotlessCheck) + 테스트
./gradlew test            # 테스트만
./gradlew spotlessApply   # 코드 포맷 적용
```

- 테스트 커버리지 리포트: `build/reports/jacoco/test/html/index.html`
- 처음 빌드하면 Git pre-commit 훅이 자동으로 설정됩니다. 커밋할 때 스테이징된 Java 파일에 포맷이 적용됩니다.

### API 문서

앱을 실행한 뒤 http://localhost:8080/swagger-ui.html 에서 확인합니다. 운영(prod)에서는 기본으로 꺼져 있습니다.

## 프로필과 환경 변수

| 프로필 | 용도 | 접속 정보 |
| --- | --- | --- |
| (없음) | 테스트 | Testcontainers가 주입 |
| `local` | 로컬 개발 (`bootRun` 기본값, `bootTestRun`) | `bootRun`은 프로젝트 루트의 `.env`, `bootTestRun`은 Testcontainers가 주입 |
| `prod` | 운영 | 배포 환경의 환경 변수 |

`prod`에 필요한 환경 변수: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `JWT_SECRET`(32자 이상), `MAIL_USERNAME`, `MAIL_PASSWORD`(Gmail 앱 비밀번호), `SWAGGER_ENABLED`(선택)

## 프로젝트 구조

```
src/main/java/com/restart/api
|-- domain            # 도메인별 controller, service, repository, entity, dto, exception
|-- global
|   |-- common        # ApiResponse, PageResponse, BaseEntity
|   |-- config        # Security, Swagger, JPA/QueryDSL, Clock, CORS
|   |-- exception     # ErrorCode, BusinessException, GlobalExceptionHandler
|   `-- security      # JWT 발급·검증, 인증/인가 실패 응답
`-- infra             # 메일 발송, (예정) 외부 API 연동

src/main/resources
|-- application.yaml          # 공통
|-- application-local.yaml    # 로컬
|-- application-prod.yaml     # 운영
`-- db/migration              # Flyway (V{yyyyMMddHHmm}__{설명}.sql)

docs
|-- adr/              # 기술 결정 기록
|-- design/           # 기능 설계 문서
`-- erd.md            # ERD (Mermaid)
```

## 협업 규칙

| 항목 | 규칙 |
| --- | --- |
| 브랜치 | `develop`(기본) / `main`(운영). 작업 브랜치는 `<type>/#<이슈번호>-<설명>` |
| 커밋 | `type: 제목 (#이슈번호)` (Conventional Commits, 제목 한글) |
| PR | `type: 제목`, `Closes #이슈번호`, feature -> develop은 Squash merge, develop -> main은 Merge commit. 사람 승인은 필수가 아님 |
| 코드 리뷰 | CodeRabbit 코멘트 처리 + 작성 세션과 분리한 자체 리뷰(`/review-be` 등) 후 작성자가 병합(develop -> main은 BE 파트장), Pn 룰(P1 꼭 반영 / P2 적극 고려 / P3 제안) |
| 코드 스타일 | Google Java Style (Spotless), pre-commit 훅 + CI `spotlessCheck` |

이슈와 PR은 저장소의 템플릿(`.github/`)을 씁니다. 전체 규칙은 [docs/convention.md](docs/convention.md)에 있습니다.
