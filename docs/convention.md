# 리스타트 백엔드 협업 규칙

> 백엔드 팀 규칙의 기준 문서입니다. 다른 곳(노션 등)에 있는 사본보다 이 문서가 우선합니다. 규칙을 바꿀 때는 이 문서를 PR로 수정합니다.
> 규칙은 있지만 값이 정해지지 않은 곳은 `미정`으로 표시합니다. 결정이 필요한 항목은 GitHub Issue로 관리하고, 정해지면 이 문서에 반영합니다.

- 백엔드 팀원: 3명 (`@daeun0o0`, `@onaflw`, `@raonPsm`)
- 저장소: [`IT-Cotato/14th-Restart-BE`](https://github.com/IT-Cotato/14th-Restart-BE)
- 최종 수정일: 2026-12-28

---

# 1. Ground Rule

1. **소통 채널**
    - 일상 소통과 질문, 공지는 디스코드에서 합니다.
    - 회의록과 API 진행 현황은 노션에 기록합니다.
    - 팀 규칙은 이 문서(`docs/convention.md`)가 기준입니다.
    - 긴급 연락(장애, 당일 일정 변경 등)은 카카오톡으로 합니다.
2. **작업 공유는 GitHub Issue + Projects로 합니다.**
    - 작업을 시작하기 전에 이슈를 만들고 본인을 Assign합니다.
    - 상태는 Projects 칸반(`Todo` / `In Progress` / `In Review` / `Done`)으로 관리합니다.
    - GitHub 알림은 디스코드 채널에 연동합니다.
3. **지연은 예상되는 즉시 공유합니다.**
    - 마감을 못 지킬 것 같으면 알게 된 즉시 디스코드에 사유와 예상 완료일을 공유합니다.
    - 마감 당일에 처음 알리는 일은 없도록 합니다.
4. **반나절 넘게 막히면 질문합니다.**
    - 혼자 반나절 이상 진척이 없으면 질문합니다.
    - 질문할 때는 상황, 시도한 방법, 에러 로그, 관련 브랜치나 PR 링크를 함께 남깁니다.
5. **공통 영역을 바꿀 때는 팀에 공유합니다.** 대상은 공통 코드(`global/`), Entity, DB Schema(Flyway), API Spec입니다.
    - 평소에는 어떤 작업을 하는지만 디스코드에 공유하고 바로 시작합니다. 자세한 내용은 PR에 적습니다.
    - 테이블 구조를 크게 바꾸거나 인증/보안처럼 다른 사람 작업에 영향이 큰 변경은 시작하기 전에 디스코드에 미리 알립니다. 확인을 기다리지 않고 시작해도 됩니다.
    - 공통 영역을 바꾼 PR에는 `shared-change` 라벨을 붙입니다. 병합 조건은 다른 PR과 같습니다.
    - 공통 변경은 기능 PR에 함께 넣어도 됩니다. 다른 사람이 먼저 써야 하거나, 기존 동작이 바뀌어 따로 되돌려야 할 수 있으면 별도 PR로 나누는 것을 권장합니다.
    - API Spec 변경은 FE에도 공유합니다.
6. **기록 위치**
    - 회의록은 노션에 둡니다.
    - 기술적인 설계 결정은 레포 `docs/adr/`에 ADR로 남깁니다.
    - 아직 정하지 못한 항목은 GitHub Issue로 만들어 담당자와 기한을 정합니다.
7. **정기 회의:** 주 1회 온라인, 30분 내외로 합니다. 진행 상황, 블로커, 다음 주 계획을 공유합니다.
    - 요일과 시간: `미정`

---

# 2. Code Convention

## 결정 사항

- **스타일 가이드:** Google Java Style Guide를 따릅니다.
- **Formatter/Linter:**
    - Spotless(google-java-format)를 씁니다.
    - **Git pre-commit hook으로 포맷을 자동 적용합니다.**
        - 커밋할 때 스테이징된 `.java` 파일에만 `spotlessApply`를 적용하고, 포맷한 결과를 다시 스테이징합니다.
        - 같은 파일에 스테이징하지 않은 변경이 섞여 있으면, 의도하지 않은 변경이 커밋되지 않도록 커밋을 멈추고 안내합니다.
    - **훅 설치:**
        - 훅 스크립트는 레포 `.githooks/pre-commit`에 커밋해 둡니다.
        - Gradle 태스크가 빌드할 때 `git config core.hooksPath .githooks`를 자동으로 설정합니다. 클론 후 첫 빌드부터 적용되고, 따로 설치할 필요가 없습니다.
    - **CI 검사:** 훅은 `--no-verify`로 건너뛸 수 있으므로, CI에서 `spotlessCheck`를 한 번 더 돌립니다. 실패하면 병합하지 않습니다.
    - 공통 에디터 설정은 `.editorconfig`로 공유합니다.
- **주요 네이밍 규칙:**

| 대상 | 규칙 | 예시 |
| --- | --- | --- |
| 클래스 | PascalCase | `SupportProgramService` |
| 메서드, 변수 | camelCase, 메서드는 동사로 시작 | `findProgramsByRegion()` |
| 테스트 메서드 | 영어로 `대상_상황_결과`, 각 부분은 camelCase. 한글 설명은 `@DisplayName`에 적음 | `handle_unsupportedMethod_returns405()` + `@DisplayName("지원하지 않는 메서드는 405로 응답한다")` |
| 상수, enum 값 | UPPER_SNAKE_CASE | `MAX_PAGE_SIZE`, `PROGRAM_NOT_FOUND` |
| 테이블 | snake_case, 단수형 | `support_program`, `user_schedule` |
| 컬럼 | snake_case | `apply_end_date` |
| PK / FK | `id` / `{참조테이블}_id` | `user_id` |
| 생성/수정 시각 | `created_at`, `updated_at` (BaseEntity) | |
| API URI | kebab-case, 복수형 | `/api/v1/support-programs` |
| JSON 필드 | camelCase | `applyEndDate` |
| ID 필드, path 변수 | `{리소스 전체 이름}Id`. 같은 리소스는 어느 API에서든 같은 이름 | `supportProgramId`, `closureStepId`, `scheduleId` (`programId`, `stepId`처럼 줄이지 않음) |
| boolean 필드 | `is` 접두어 없이 형용사/과거분사 | `bookmarked`, `verified`, `newUser`, `onboardingCompleted` |
| DTO | `{동작}{도메인}Request` / `{도메인}{용도}Response` | `CreateScheduleRequest`, `ProgramDetailResponse` |
| Flyway 파일 | `V{yyyyMMddHHmm}__{설명}.sql` | `V202611081430__create_support_program.sql` |

> Flyway 버전을 순번(V1, V2...) 대신 타임스탬프로 쓰면 여러 명이 동시에 마이그레이션을 추가해도 버전이 충돌하지 않습니다.

- **패키지 구조:** 도메인형

```
com.restart.api
|-- domain
|   |-- user
|   |   |-- controller
|   |   |-- service
|   |   |-- repository
|   |   |-- entity
|   |   |-- dto
|   |   |   |-- request
|   |   |   `-- response
|   |   `-- exception        # UserErrorCode
|   |                        # user: 회원, 온보딩 프로필, 사업자 인증
|   |-- auth                 # 로그인, 토큰, 이메일 인증, 카카오 로그인
|   |-- program              # 지원사업, 북마크, 맞춤 추천, 동기화 배치
|   |-- schedule             # 일정, 진행도 대시보드
|   |-- guide                # 폐업 단계별 가이드라인(ClosureStep)
|   `-- region               # 지역 코드 (공통 조회)
|-- global
|   |-- config               # Security, Swagger, JPA Auditing 등
|   |-- common               # ApiResponse, BaseEntity, PageResponse
|   |-- exception            # BusinessException, ErrorCode, GlobalExceptionHandler
|   `-- security             # JWT 필터, 인증 처리
`-- infra
    |-- external
    |   |-- bizinfo          # 기업마당
    |   |-- gov24            # 보조금24
    |   |-- nts              # 국세청 사업자 진위확인
    |   `-- kakao            # 카카오 OAuth
    `-- mail                 # 이메일 발송
```

- **계층별 역할:**

| 계층 | 역할 | 하지 않는 것 |
| --- | --- | --- |
| Controller | 요청 검증(`@Valid`), Service 호출, `ApiResponse`로 감싸서 반환 | 비즈니스 로직, Repository 직접 호출 |
| Service | 비즈니스 로직, 트랜잭션 경계 (`@Transactional`, 조회는 `readOnly = true`), Entity <-> DTO 변환 | HTTP 관련 처리(Request/Response 객체 의존) |
| Repository | 데이터 접근 (Spring Data JPA, 동적 쿼리는 QueryDSL) | 비즈니스 판단 |
| Entity | 도메인 상태와 상태 변경 메서드 | 응답으로 직접 노출 |

- **추가 규칙:**
    - **DTO:** Java `record`로 작성합니다. Entity는 Controller 밖으로 노출하지 않습니다.
    - **Entity:**
        - `@Setter`를 쓰지 않고, 의미 있는 메서드로 상태를 바꿉니다(예: `schedule.reschedule(...)`).
        - 기본 생성자는 `@NoArgsConstructor(access = PROTECTED)`로 둡니다.
    - **예외:**
        - 도메인별 `ErrorCode` enum(예: `ProgramErrorCode`)을 정의하고 `BusinessException`으로 던집니다.
        - 예외 처리는 `GlobalExceptionHandler`(`@RestControllerAdvice`) 한 곳에서 합니다.
    - **공통화:** 두 도메인 이상에서 쓰는 것만 `global/`로 올립니다. 미리 공통화하지 않습니다.
    - **주석:** "무엇"이 아니라 "왜"를 씁니다. 주석 처리한 코드와 쓰지 않는 import, 코드는 남기지 않습니다.
    - **TODO:** `// TODO(#이슈번호): 내용`처럼 이슈와 연결된 것만 허용합니다.

---

# 3. Git Convention

## 3-1. Commit Convention

[Conventional Commits](https://www.conventionalcommits.org/) 기반입니다.

### 커밋 메시지 형식

```
type: 제목 (#이슈번호)

- 본문 (선택, 무엇을 왜 바꿨는지)
```

- type은 영문 소문자, 제목과 본문은 한글로 씁니다.
- 제목은 50자 이내로 쓰고 마침표를 찍지 않습니다.
- 하나의 커밋에는 하나의 논리적 변경만 담습니다. 빌드가 깨지는 중간 상태의 커밋은 피합니다.

### 커밋 타입

| Type | 사용 기준 |
| --- | --- |
| `feat` | 새로운 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 동작 변경 없는 코드 구조 개선 |
| `test` | 테스트 추가, 수정 |
| `docs` | 문서 수정 (README, docs/, 주석) |
| `style` | 포맷팅 등 동작에 영향 없는 변경 |
| `chore` | 빌드 설정, 의존성, 기타 잡무 |
| `ci` | CI/CD, 배포 스크립트, Terraform |
| `perf` | 성능 개선 |
| `hotfix` | 운영 긴급 수정 |

### 작성 예시

```
feat: 지원사업 목록 조회 API 추가 (#12)

- 지역/업종 필터 추가
- 신청기간 파싱 실패 시 마감일 null 처리
```

```
fix: 일정 수정 시 종료일 검증 누락 수정 (#27)
```

---

## 3-2. Branch Strategy

간소화 Git Flow를 씁니다. release 브랜치는 두지 않습니다.

### 브랜치 구조

```
main      --*---------------*--        운영 배포
             \             /
develop    ---*---*---*---*---         통합, 개발 서버 배포
               \ /     \ /
feature/#12     *       *  feature/#15
```

### 브랜치별 역할

| 브랜치 | 역할 | 생성 기준 | 병합 대상 |
| --- | --- | --- | --- |
| `main` | 운영 배포 브랜치. 병합 시 운영 서버 자동 배포(예정) | 상시 유지 | - |
| `develop` | 개발 통합 브랜치. 병합 시 개발 서버 자동 배포(예정) | 상시 유지 (기본 브랜치) | `main` |
| `feature/*` | 기능 개발 | `develop`에서 생성 | `develop` |
| `fix/*` | 버그 수정 | `develop`에서 생성 | `develop` |
| `refactor/*`, `chore/*`, `docs/*` | 리팩터링, 설정, 문서 | `develop`에서 생성 | `develop` |
| `hotfix/*` | 운영 긴급 수정 | `main`에서 생성 | `main`, `develop` |

### 브랜치명 형식

```
type/#이슈번호-짧은-설명

feature/#12-support-program-list
fix/#27-schedule-date-validation
hotfix/#40-login-500-error
```

### 병합 규칙

- `feature/*` 등 -> `develop`: **Squash merge** (PR 1개 = develop 커밋 1개)
- `develop` -> `main`: **Merge commit** (배포 단위가 기록에 남도록)
- 병합한 브랜치는 자동으로 삭제합니다(GitHub `Automatically delete head branches` 설정).
- 충돌은 PR 작성자가 해결합니다. `develop`을 rebase하거나 merge해서 해결하고, 공통 영역 충돌이면 해당 코드 작성자와 같이 봅니다.
- 오래된 브랜치를 피하기 위해 작업 중에도 `develop` 변경을 자주 반영합니다.

### 저장소 보호 규칙 (GitHub Branch protection / Rulesets)

- `main`과 `develop`에는 직접 push와 force push를 할 수 없습니다.
- 병합 조건은 PR, CI(`spotlessCheck`, `build`) 통과, 모든 리뷰 대화 Resolve입니다. 사람 승인은 강제하지 않습니다. 대신 병합 전에 CodeRabbit 리뷰와 자체 리뷰를 마칩니다([코드리뷰 규칙](#코드리뷰-규칙)). `develop` -> `main` 배포 PR은 자체 리뷰를 생략합니다.
- 새 커밋이 push되면 기존 승인은 무효가 됩니다(Dismiss stale approvals).
- **CODEOWNERS:** 공통 영역은 백엔드 전원을 Code Owner로 지정해 리뷰 요청이 자동으로 가게 합니다. 공통 변경을 알리는 용도이며 승인은 필수가 아닙니다.

```
# .github/CODEOWNERS
/src/main/java/com/restart/api/global/   @<backend-member-1> @<backend-member-2> @<backend-member-3>
/src/main/resources/db/migration/        @<backend-member-1> @<backend-member-2> @<backend-member-3>
/build.gradle                            @<backend-member-1> @<backend-member-2> @<backend-member-3>
/.github/                                @<backend-member-1> @<backend-member-2> @<backend-member-3>
```

> `develop` Ruleset에서 Required approvals는 0으로 두고 Require review from Code Owners는 끕니다. 켜면 Code Owner가 승인할 때까지 병합할 수 없습니다.

---

# 4. PR 및 Code Review

## PR 규칙

### PR 제목 형식

```
type: 제목
```

- 커밋 컨벤션과 같은 type을 씁니다.
- Squash merge를 하면 PR 제목이 develop의 커밋 메시지가 되고, GitHub가 끝에 `(#PR번호)`를 자동으로 붙입니다.
- 이슈 번호는 제목에 넣지 않고 본문에 `Closes #이슈번호`로 씁니다.
- 예: `feat: 지원사업 목록 조회 API 추가`

### PR 규칙

- **이슈 연결:** 본문에 `Closes #이슈번호`를 써서, `develop`에 병합될 때 이슈가 자동으로 닫히게 합니다. `main` 대상 hotfix PR은 자동으로 닫히지 않으므로 `Refs #이슈번호`를 쓰고, 이후 `develop` 반영 PR에 `Closes #이슈번호`를 씁니다.
- **적정 범위:** PR 하나에는 이슈 하나를 담고, 변경은 400줄 이내를 권장합니다(테스트와 자동 생성 코드는 제외). 넘어가면 PR을 나눕니다.
- **PR 생성 전 필수 확인:**
    1. `./gradlew build`가 로컬에서 통과합니다(포맷은 pre-commit hook이 처리합니다).
    2. 새 기능에는 테스트를 작성했습니다.
- **병합 전 필수 확인:**
    1. CodeRabbit 리뷰 코멘트를 모두 확인하고, 반영하거나 반영하지 않는 사유를 답글로 남깁니다.
    2. 코드를 작성한 세션과 분리해 자체 리뷰하고, P1~P3 지적을 모두 검토합니다(`develop` -> `main` 배포 PR은 생략).
- **API/DB 변경 시 문서 반영:**
    - API가 바뀌면 Swagger 어노테이션과 노션 API 명세를 같은 PR 안에서 수정합니다.
    - DB가 바뀌면 Flyway 마이그레이션을 추가하고 `docs/erd.md`를 수정합니다.
- **병합:** CodeRabbit 리뷰와 자체 리뷰를 마치고 CI가 통과하면 **PR 작성자**가 병합합니다. `develop` -> `main` 병합은 BE 파트장이 합니다.
- **라벨:** `feat`, `fix`, `refactor`, `chore`, `docs`, `hotfix`, `shared-change`

### PR 본문 템플릿 (`.github/pull_request_template.md`)

```
## 관련 이슈

Closes #

## 작업 내용

<!-- 이 PR에서 무엇을, 왜 했는지 -->

## 주요 변경 사항

-

## 테스트 결과

<!-- 추가한 테스트, 수동 테스트 방법과 결과 (Swagger 캡처 등) -->

## API/DB 변경 사항

<!-- 없으면 "없음". 있으면 변경된 API, 마이그레이션 파일명, 노션 명세 반영 여부 -->

## 자체 리뷰

<!-- P1~P3는 모두 검토하고, 반영하지 않은 P1, P2만 이유와 함께 적는다. CodeRabbit 지적은 해당 코멘트에 답글로 남긴다 -->

- 방법: <!-- 예: /review-be (새 세션) -->
- 반영하지 않은 P1, P2: <!-- 없으면 "없음" -->

## 리뷰 요청 사항

<!-- 리뷰어가 특히 봐줬으면 하는 부분 -->

## 체크리스트

- [ ] `./gradlew build`가 로컬에서 통과했습니다.
- [ ] 새 기능/수정에 대한 테스트를 작성했습니다.
- [ ] CodeRabbit 리뷰를 모두 확인하고 반영 또는 답글을 남겼습니다.
- [ ] 코드를 작성한 세션과 분리해 자체 리뷰하고, P1~P3 지적을 모두 검토했습니다.
- [ ] API 변경 시 Swagger와 노션 명세를 수정했습니다.
- [ ] DB 변경 시 Flyway 마이그레이션과 ERD를 반영했습니다.
- [ ] 공통 영역 변경 시 `shared-change` 라벨을 붙였고, 영향이 큰 변경은 디스코드에 미리 알렸습니다.
```

### 이슈 템플릿 (`.github/ISSUE_TEMPLATE/*.yml`, GitHub Issue Forms)

이슈 제목 접두어와 라벨은 템플릿별로 자동으로 붙습니다.

**Feature** (`[Feat] 제목`, 라벨 `feat`)

```
## 기능 설명
<!-- 무엇을, 왜 만드는지 -->

## 작업 목록
- [ ]
- [ ]

## 관련 API / 화면
<!-- 노션 API 명세 링크, 피그마 링크 -->

## 완료 조건
<!-- 어떤 상태가 되면 완료인지 -->

## 참고 사항
```

**Bug** (`[Bug] 제목`, 라벨 `fix`)

```
## 버그 설명

## 재현 방법
1.
2.

## 기대 동작

## 실제 동작 / 에러 로그

## 환경
<!-- dev/prod, 관련 API, 발생 시각 -->
```

**Refactor/Chore** (`[Refactor] 제목` 또는 `[Chore] 제목`, 라벨 `refactor` 또는 `chore`)

```
## 작업 배경
<!-- 왜 필요한지 -->

## 작업 내용
- [ ]

## 영향 범위
<!-- 공통 영역에 영향이 있으면 shared-change 라벨 -->
```

## 코드리뷰 규칙

### 결정 사항

- **기본 방식:** 사람 승인 없이 CodeRabbit 리뷰와 자체 리뷰를 거쳐 작성자가 병합합니다. 공통 영역 변경(`shared-change`)도 같습니다.
- **CodeRabbit 리뷰:** 코멘트를 모두 처리합니다. 반영하지 않으면 해당 코멘트에 답글로 이유를 남깁니다.
- **자체 리뷰:** 코드를 작성한 세션과 분리된 새 세션이나 서브 에이전트에서 `/review-be` 같은 리뷰 스킬로 합니다.
    - 긴급 `hotfix/*` PR도 병합 전에 합니다. `develop` -> `main` 배포 PR만 `develop`에서 이미 리뷰했으므로 생략합니다.
    - 작성한 세션은 자기 판단을 이미 옳다고 보고 있어 같은 실수를 놓치기 쉽습니다. 그 세션에서 이어서 리뷰하지 않습니다.
    - 리뷰하는 쪽에는 PR 변경 내용, 이슈, 컨벤션만 전달하고 작성자의 판단은 넘기지 않습니다.
    - P1~P3 지적을 모두 검토하고, 반영할지는 작성자가 판단합니다. 반영하지 않은 P1, P2는 PR 본문의 `자체 리뷰`에 이유를 남깁니다.
- **사람 리뷰:** 필수가 아닙니다. 필요하면 작성자가 리뷰어를 지정해 요청합니다.
    - 요청받은 사람은 24시간 안에 리뷰하고, 넘기면 작성자가 디스코드에서 리마인드합니다.
- **리뷰 의견 표시 방법:** Pn 룰을 씁니다(뱅크샐러드 방식을 3단계로 간소화했습니다). 코멘트 앞에 표시합니다.

| 표시 | 의미 | 처리 |
| --- | --- | --- |
| `P1` | 꼭 반영해야 함 (버그, 보안, 컨벤션 위반) | 가장 먼저 검토합니다. 반영하지 않으면 이유를 꼭 남깁니다. |
| `P2` | 적극 고려 | 반영하거나, 반영하지 않는 이유를 남깁니다. |
| `P3` | 사소한 제안, 취향 | 검토한 뒤 반영하지 않아도 됩니다. 자체 리뷰 지적이면 이유를 적지 않아도 됩니다. |

- **수정 후 재리뷰:** P1을 반영했거나 코드를 크게 고쳤으면 고친 부분을 같은 방식으로 다시 자체 리뷰합니다. 그 외의 작은 수정이면 바로 병합할 수 있습니다.
- **최종 병합 담당:** PR 작성자입니다(`develop` -> `main`은 BE 파트장).
- **의견 충돌 해결 방식:**
    - 코멘트가 3번 넘게 오가면 디스코드나 통화로 논의합니다.
    - 그래도 결론이 안 나면 백엔드 3명 다수결로 정하고, 그다음은 BE 파트장이 결정합니다.
    - 결과는 PR에 남기고, 기술 결정이면 ADR로 기록합니다.
- **긴급 PR 처리 방식:**
    - `hotfix/*`도 병합 조건은 다른 PR과 같습니다.
    - 병합 전에 디스코드에 장애 내용과 수정 내용을 알립니다. 확인을 기다리지 않고 병합할 수 있습니다.
    - `main`과 `develop` 모두에 반영합니다. `main`에 병합한 뒤 `develop`에서 `fix/*` 브랜치를 만들어 hotfix 커밋을 cherry-pick하고, `develop`으로 PR을 보냅니다.

---

# 5. 기술 스택

| 구분 | 선택 기술 | 사용 목적 및 도입 이유 |
| --- | --- | --- |
| Language | Java 25 | 최신 LTS입니다. record, pattern matching, virtual thread를 쓸 수 있습니다. |
| Framework | Spring Boot 4.1, Spring Web MVC | 국내 백엔드 표준이라 팀원 모두 익숙합니다. Validation, Actuator 등 필요한 기능이 생태계에 다 있습니다. |
| Database | MySQL 8.4 (AWS RDS), Flyway | 지원사업과 사용자 조건, 일정을 관계형으로 매칭하는 구조라 RDB가 적합합니다. 스키마 변경은 Flyway로 버전 관리해서 팀원 간 DB 불일치를 막습니다. 로컬(docker compose)과 테스트(Testcontainers)도 같은 `mysql:8.4`를 씁니다. |
| ORM | Spring Data JPA, QueryDSL | 기본 CRUD는 JPA로 처리합니다. 지역, 업종, 폐업 시점, 운영 기간 등 여러 조건을 조합하는 지원사업 매칭은 타입 안전한 동적 쿼리(QueryDSL)로 작성합니다. 원본(`com.querydsl`)은 Hibernate 7(Boot 4)을 지원하지 않아 OpenFeign 포크(`io.github.openfeign.querydsl`)를 씁니다. |
| Authentication | Spring Security, 카카오 OAuth2 + email/password, JWT | 가입 부담을 줄이려고 카카오 로그인을 제공합니다. 소셜 계정이 없는 사용자를 위해 이메일 가입도 둡니다. 서버를 무상태로 유지하려고 JWT(Access/Refresh)를 씁니다. 카카오는 Authorization Code 방식입니다. FE가 인가 코드를 받아 `POST /api/v1/auth/kakao`로 넘기면, BE가 카카오 토큰과 사용자 정보로 교환한 뒤 JWT를 발급합니다. |
| Cache/Token | Redis | Refresh Token 저장(만료 TTL, 로그아웃 시 폐기), 이메일 인증번호 저장(TTL), 자주 조회하는 지원사업 목록 캐시에 씁니다. |
| Scheduling | Spring Scheduler (`@Scheduled`) | 기업마당과 보조금24 지원사업을 일 1회 동기화합니다. 단일 서버 기준이라 Spring Batch는 과하다고 판단했습니다. |
| API Documentation | springdoc-openapi (Swagger UI) | 코드에서 명세를 자동으로 생성해서 FE가 바로 호출하고 확인할 수 있습니다. 노션 명세는 진행 상황 관리용입니다. |
| Test | JUnit 5, Mockito, Testcontainers(MySQL), JaCoCo | Service는 Mockito로 단위 테스트를, Repository와 API는 실제 MySQL 컨테이너로 통합 테스트를 합니다(H2와 MySQL의 동작 차이를 없앱니다). JaCoCo 커버리지는 PR에 표시만 하고 기준치는 강제하지 않습니다. |
| Infra/Deployment | AWS EC2, RDS, Docker, Terraform | 앱을 Docker 이미지로 배포해 환경 차이를 없앱니다. 인프라(EC2, RDS, 보안그룹 등)는 Terraform으로 코드화해서 재현 가능하게 하고 변경 이력을 PR로 리뷰합니다. |
| CI/CD | GitHub Actions | PR마다 `spotlessCheck`와 `build`(테스트 포함)를 실행하고 JaCoCo 리포트를 남깁니다. `develop`에 병합되면 개발 서버, `main`에 병합되면 운영 서버에 자동 배포할 예정입니다. |
| Monitoring | `미정` 메트릭: Prometheus + Grafana / 로그: ELK (대안: Loki, CloudWatch Logs) | Actuator + Micrometer로 응답 시간, 에러율, JVM, DB 커넥션 지표를 Prometheus로 수집하고 Grafana 대시보드와 알림(디스코드)으로 봅니다. 로그는 중앙에서 모아 검색하고, 공공 API 동기화 실패나 운영 장애를 추적합니다. ELK는 Elasticsearch가 메모리를 많이 써서 단일 EC2 규모에는 부담이 될 수 있습니다. 같은 Grafana 생태계인 Loki나 AWS 관리형인 CloudWatch Logs와 비용, 리소스를 비교한 뒤 정합니다. |
| 기타 | Lombok, Spring Actuator, CodeRabbit | 보일러플레이트를 줄이고(Lombok), 헬스체크와 모니터링을 하고(Actuator), 1차 자동 리뷰로 리뷰어 부담을 줄입니다(CodeRabbit). |
| OCR | `미정` | 시뮬레이터의 서류 촬영 입력에 씁니다. 처리 위치(브라우저 / 서버)와 도구, 사진과 개인정보 처리 방식이 정해지지 않았습니다. |

---

# 6. API Convention

## 결정 사항

- **URI 규칙:**
    - 기본 경로는 `/api/v1`입니다.
    - 리소스는 복수 명사, kebab-case로 씁니다.
    - 동사를 쓰지 않고 HTTP Method로 동작을 표현합니다. 예외는 두 가지만 허용합니다.
        - `/auth/*`: 로그인, 재발급, 로그아웃처럼 리소스로 표현하기 어려운 인증 동작
        - `/{컬렉션}/bulk`: 컬렉션 일괄 처리 (예: 가이드 절차를 일정으로 한 번에 추가)
    - 하위 리소스는 2단계까지만 씁니다.
    - 로그인한 사용자 본인의 리소스는 `/users/me`로 씁니다.
    - 식별자는 path(`{supportProgramId}`), 필터와 정렬, 페이지는 query로 받습니다. path 변수 이름은 JSON의 ID 필드 이름과 같게 씁니다.
    - 사용자와 리소스의 관계(북마크, 찜)는 `/users/me/{관계}/{리소스}/{id}`에 PUT(추가)과 DELETE(해제)로 표현합니다.

```
GET    /api/v1/support-programs?region=SEOUL&page=0&size=20
GET    /api/v1/support-programs/{supportProgramId}
GET    /api/v1/users/me
POST   /api/v1/users/me/schedules
POST   /api/v1/users/me/schedules/bulk                          (예외: 일괄 처리)
PATCH  /api/v1/users/me/schedules/{scheduleId}
DELETE /api/v1/users/me/schedules/{scheduleId}
PUT    /api/v1/users/me/bookmarks/support-programs/{supportProgramId}
DELETE /api/v1/users/me/bookmarks/support-programs/{supportProgramId}
POST   /api/v1/auth/login                                       (예외: 인증)
POST   /api/v1/auth/reissue                                     (예외: 인증)
```

- **HTTP Method / Status:**

| 상황 | Method | Status |
| --- | --- | --- |
| 조회 | GET | 200 |
| 생성 | POST | 201 |
| 일괄 생성 (`/bulk`) | POST | 201 |
| 멱등 추가 (북마크, 찜) / 전체 교체 (프로필) | PUT | 200 (이미 있어도 200) |
| 부분 수정 | PATCH | 200 |
| 삭제 | DELETE | 200 (`data: null`) |
| 입력값 오류 | - | 400 |
| 인증 실패 / 권한 없음 | - | 401 / 403 |
| 리소스 없음 | - | 404 |
| 상태 충돌 (중복 등) | - | 409 |
| 서버 오류 | - | 500 |

- **공통 응답 구조:** 성공과 실패 모두 같은 구조(`ApiResponse<T>`)로 돌려주고, HTTP Status도 정확하게 내려보냅니다.

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청에 성공했습니다.",
  "data": {
    "supportProgramId": 1,
    "title": "희망리턴패키지 원스톱폐업지원",
    "applyEndDate": "2026-12-31"
  }
}
```

페이지 응답은 `data` 안에 다음 구조로 담습니다(page는 0부터 시작합니다).

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청에 성공했습니다.",
  "data": {
    "content": [],
    "page": 0,
    "size": 20,
    "totalElements": 0,
    "totalPages": 0,
    "hasNext": false
  }
}
```

- 전체 개수 필드는 페이지 응답이 아니어도 `totalElements`로 통일합니다(예: 맞춤 추천의 `내가 받을 수 있는 지원 N건`). `totalCount`, `count` 같은 다른 이름은 쓰지 않습니다.
- 페이지네이션 방식(오프셋 / 커서)은 FE의 무한 스크롤 여부가 정해진 뒤 확정합니다(`미정`). 위 구조는 오프셋 방식 기준입니다.

- **에러 응답 구조:**
    - 에러 코드는 `{도메인}_{의미}` 형식의 UPPER_SNAKE_CASE 문자열입니다.
    - 도메인별 `ErrorCode` enum에 HTTP Status, code, message를 함께 정의합니다.

```json
{
  "success": false,
  "code": "PROGRAM_NOT_FOUND",
  "message": "지원사업을 찾을 수 없습니다.",
  "data": null
}
```

Validation 실패는 `data`에 필드별 오류를 배열로 담습니다. 시작일과 종료일 비교처럼 특정 필드에 속하지 않는 오류는 `field`가 `null`입니다.

```json
{
  "success": false,
  "code": "COMMON_INVALID_INPUT",
  "message": "입력값이 올바르지 않습니다.",
  "data": [
    { "field": "email", "reason": "이메일 형식이 아닙니다." },
    { "field": "password", "reason": "8자 이상이어야 합니다." }
  ]
}
```

| 공통 에러 코드 | Status | 발생 조건 |
| --- | --- | --- |
| `COMMON_INVALID_INPUT` | 400 | Validation 실패, 잘못된 형식 |
| `AUTH_UNAUTHORIZED` | 401 | 토큰 없음 |
| `AUTH_INVALID_TOKEN` | 401 | 토큰 위조, 형식 오류 |
| `AUTH_EXPIRED_TOKEN` | 401 | Access Token 만료 (FE는 reissue 호출) |
| `AUTH_FORBIDDEN` | 403 | 권한 없음 |
| `COMMON_NOT_FOUND` | 404 | 존재하지 않는 URI |
| `COMMON_METHOD_NOT_ALLOWED` | 405 | 지원하지 않는 HTTP Method |
| `COMMON_UNSUPPORTED_MEDIA_TYPE` | 415 | 지원하지 않는 Content-Type (예: JSON API에 `text/plain`) |
| `COMMON_INTERNAL_ERROR` | 500 | 처리하지 못한 서버 오류 |

- **인증/권한 표시 방식:**
    - 인증 헤더는 `Authorization: Bearer {accessToken}`입니다.
    - 권한은 `PUBLIC`(인증 불필요), `USER`, `ADMIN` 3단계입니다.
    - Swagger에서는 `@SecurityRequirement`로 표시하고, 노션 명세에서는 `인증/권한` 속성으로 표시합니다.
    - Access Token 만료는 30분, Refresh Token 만료는 14일입니다(Redis에 저장하고, 재발급할 때마다 새로 발급하는 Rotation 방식).
    - **토큰 전달 방식:**
        - Access Token은 응답 Body로 보내고, FE는 메모리에만 보관합니다(localStorage에 두지 않습니다).
        - Refresh Token은 `HttpOnly`, `Secure`, `SameSite=Lax`, `Path=/api/v1/auth` 쿠키로 보냅니다. JS에서 읽을 수 없어 XSS로 탈취되지 않습니다.
        - `POST /auth/reissue`는 Body 없이 쿠키로 재발급합니다. `POST /auth/logout`은 Redis의 토큰을 지우고 쿠키를 만료(`Max-Age=0`)시킵니다.
        - CORS는 허용 Origin을 명시하고 `allowCredentials = true`로 설정합니다(와일드카드 `*` 금지).
        - `SameSite=Lax`는 FE와 API가 같은 상위 도메인(예: `restart.kr`, `api.restart.kr`)을 쓴다는 전제입니다. 도메인 구성은 `미정`입니다.
- **기타 규칙:**
    - 일시는 ISO-8601에 offset을 포함합니다(`2026-11-08T14:30:00+09:00`). 날짜만 있으면 `2026-11-08`입니다.
    - 일시(`Instant`/`OffsetDateTime`)는 DB에 UTC로 저장하고, 응답에서 KST(+09:00)로 변환합니다.
    - 날짜만 있는 값(일정 `startDate`/`endDate`, 신청기간 등 `LocalDate`)은 시간대 변환 없이 KST 기준 날짜 그대로 `DATE` 컬럼에 저장합니다.
    - "오늘"(D-day, 마감 여부)은 `Asia/Seoul` 기준으로 계산합니다. `Clock` 빈을 주입해서 쓰면 테스트에서 날짜를 고정할 수 있습니다.
    - 값이 없는 필드도 응답에서 빼지 않고 `null`로 내려보냅니다. 명세에 Nullable 여부를 반드시 표시합니다.
        - 예: 신청기간이 "예산 소진 시까지"라서 파싱에 실패하면 `applyEndDate: null`입니다.
    - 빈 목록은 `null`이 아니라 `[]`로 보냅니다.
    - enum은 UPPER_SNAKE_CASE 문자열로 보냅니다(예: `"region": "SEOUL"`).

---

# 7. API 명세서

> 실제 스펙의 원본은 Swagger(springdoc)입니다. 노션 DB는 API 목록, 진행 상황, FE 연동 상태를 관리하는 용도입니다.

## 7-1. 데이터베이스 표 속성

| 속성 | 사용 여부 | Notion 속성 유형 | 값 |
| --- | --- | --- | --- |
| API 이름 | O | Title | 예: 지원사업 목록 조회 |
| 도메인 | O | Select | `auth`, `user`, `program`, `schedule`, `guide`, `region` |
| HTTP Method | O | Select | `GET`, `POST`, `PATCH`, `PUT`, `DELETE` |
| URI | O | Text | 예: `/api/v1/support-programs` |
| 개발 상태 | O | Status | `설계 중`, `개발 중`, `개발 완료(dev 배포)`, `FE 연동 완료` |
| 인증/권한 | O | Select | `PUBLIC`, `USER`, `ADMIN` |
| 담당자 | O | Person | |
| 프론트엔드 확인 상태 | O | Select | `미확인`, `확인 완료`, `수정 요청` |
| 관련 이슈/PR | O | URL | GitHub 이슈/PR 링크 |
| 최종 수정일 | O | Last edited time | 자동 |
| 우선순위 | O (추가) | Select | `MVP 필수`, `MVP 선택` |

**View**

- 도메인별 Board: 개발 상태로 그룹화하고, 도메인으로 필터합니다.
- 담당자별 Table: 담당자로 그룹화하고, 우선순위 순으로 정렬합니다.

## 7-2. API 상세 페이지 템플릿

````
# API 이름

## API 개요

- 설명:
- 담당자:
- 개발 상태:
- 인증/권한: PUBLIC / USER / ADMIN
- Swagger 링크:

## Endpoint

- Method:
- URI:

## Request

### Header

| 이름 | 타입 | 필수 여부 | 설명 |
|---|---|---|---|
| Authorization | String | Y | Bearer {accessToken} |

### Path/Query Parameter

| 이름 | 위치 | 타입 | 필수 여부 | 설명 |
|---|---|---|---|---|
|  |  |  |  |  |

### Request Body

| 필드 | 타입 | 필수 여부 | Validation | 설명 |
|---|---|---|---|---|
|  |  |  |  |  |

### Request Example

```json
```

## Response

### Success

- Status Code:

| 필드 (data 기준) | 타입 | Nullable | 설명 |
|---|---|---|---|
|  |  |  |  |

### Success Response Example

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청에 성공했습니다.",
  "data": {}
}
```

### Error

| Status Code | Error Code | 발생 조건 |
|---|---|---|
|  |  |  |

### Error Response Example

```json
{
  "success": false,
  "code": "",
  "message": "",
  "data": null
}
```

## 비즈니스 규칙 및 주의사항

-

## 관련 자료

- 관련 화면 (피그마):
- 관련 이슈:
- 관련 PR:

## 변경 이력

| 날짜 | 변경 내용 | 변경자 |
|---|---|---|
|  |  |  |
````

---

# 8. 개발 문서 관리

## 우리 팀의 개발 문서 관리 방식

레포 안의 `docs/`에서 코드와 함께 관리합니다(docs-as-code). 문서도 PR로 리뷰합니다.

- **관리할 문서 종류:**
    - **ADR (Architecture Decision Record):** 기술 선택이나 여러 도메인에 영향을 주는 설계 결정과 그 이유를 남깁니다. 예: 응답 형식, 인증 방식, 지원사업 매칭 방식.
    - **설계 문서:** 외부 API 연동, 배치, 복잡한 비즈니스 로직처럼 구현 전에 합의가 필요한 기능에 씁니다.
    - **ERD:** `docs/erd.md`에 Mermaid erDiagram으로 관리합니다.
    - **테스트 결과:** 별도 문서로 만들지 않고 PR 본문 `테스트 결과`에 적습니다.
- **문서 위치 (폴더 구조):** 사람이 아니라 기능 단위로 나눕니다(담당자가 바뀌어도 맥락을 찾기 쉽습니다).

```
docs/
|-- adr/
|   |-- 0000-template.md
|   `-- 0001-common-response-format.md
|-- design/
|   `-- #12-support-program-sync.md
`-- erd.md
```

- **파일명 규칙:**
    - ADR: `{4자리 순번}-{kebab-case 제목}.md`
    - 설계 문서: `#{이슈번호}-{kebab-case 기능명}.md`
- **작성 시점:**
    - ADR은 결정이 나면 바로 씁니다. 상태는 `제안` / `채택` / `폐기` / `대체됨` 중 하나입니다.
    - 설계 문서는 구현 전에 쓰고, 기능 PR보다 먼저 올리거나 같은 PR에 포함합니다.
    - ERD는 Flyway 마이그레이션이 바뀌는 PR에서 같이 수정합니다.
- **기타 규칙:**
    - ADR 템플릿 항목은 `상태`, `배경`, `결정`, `대안`, `결과(트레이드오프)`입니다.
    - 결정을 바꿀 때는 기존 ADR을 수정하지 않고 새 ADR을 쓴 뒤, 기존 ADR을 `대체됨`으로 표시합니다.
    - 공공 API 조사처럼 기획 성격의 자료는 노션에 둡니다.
