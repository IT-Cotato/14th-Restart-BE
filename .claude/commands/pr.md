# 📄 GitHub PR 생성 커맨드

## 사용법

```
/pr
```

- 인자 없이 실행하면 현재 브랜치의 변경사항을 분석해 PR 초안을 제안한다.

## 동작 순서

1. base 브랜치를 정한다. 기본은 `develop`이고, `hotfix/*`와 `develop` -> `main` 배포 PR은 `main`이다.
2. `git log`와 `git diff origin/<base>...HEAD`로 현재 브랜치의 전체 변경사항을 파악한다.
3. 브랜치명에서 이슈 번호를 추출한다. (예: `feature/#12-support-program-list` -> `#12`)
4. 변경 규모와 범위를 확인한다.
   - 변경이 400줄을 넘으면(테스트, 자동 생성 코드 제외) PR 분리를 제안한다.
   - 공통 영역(`global/`, Entity, `db/migration`, API Spec)이 기능 변경과 섞여 있으면, 다른 사람이 먼저 써야 하거나 기존 동작이 바뀌는 경우에만 분리를 제안한다.
5. 아래 PR 템플릿을 채워 초안을 작성한다.
6. **사용자 승인을 받기 전에** 초안을 `.local/claude/prs/`에 md로 저장한다. (아래 `## 초안 저장` 참고)
7. 사용자에게 초안을 보여주고 "생성할까요?" 라고 확인을 요청한다.
8. 사용자가 확인하면 `gh pr create`를 실행하고 생성된 PR URL을 출력한다.
9. 수정 요청이 있으면 해당 항목을 수정한 뒤, 수정된 초안을 다시 저장하고 확인을 요청한다.

## PR 제목 형식

```
<type>: <제목>
```

- 커밋 컨벤션과 같은 type을 쓴다 (`feat`, `fix`, `refactor`, `test`, `docs`, `style`, `chore`, `ci`, `perf`, `hotfix`).
- 이슈 번호는 제목에 넣지 않는다. Squash merge 하면 PR 제목이 develop 커밋 메시지가 되고, GitHub가 끝에 `(#PR번호)`를 붙인다.
- 예: `feat: 지원사업 목록 조회 API 추가`

## PR 템플릿

저장소의 `.github/pull_request_template.md`와 같다.

```markdown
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

## 각 항목 작성 규칙

- **관련 이슈:** 브랜치명에서 추출한 번호로 `Closes #12`처럼 쓴다. `main` 대상 hotfix PR은 `Refs #12`로 쓰고, 이후 `develop` 반영 PR에 `Closes #12`를 쓴다. 알 수 없으면 사용자에게 확인한다.
- **작업 내용:** 무엇을 왜 했는지 한두 문장으로 쓴다.
- **주요 변경 사항:** 커밋 단위가 아니라 기능 단위로 나열한다.
- **테스트 결과:** 추가한 테스트 클래스와 검증한 시나리오를 쓴다.
- **API/DB 변경 사항:** API는 `METHOD /api/v1/...`로, DB는 마이그레이션 파일명(`V{yyyyMMddHHmm}__설명.sql`)으로 쓴다. 없으면 `없음`.
- **자체 리뷰:** 실제로 한 리뷰만 쓴다. 아직 하지 않았으면 비워 두고 사용자에게 알린다. 반영하지 않은 P1, P2만 이유와 함께 쓰고, 없으면 `없음`.
- **체크리스트:** 사용자가 직접 확인하도록 체크박스로 남긴다.

## 라벨

PR 제목의 type에 맞춰 `feat`, `fix`, `refactor`, `chore`, `docs`, `hotfix` 중 하나를 붙인다.
공통 영역 변경이면 `shared-change`를 추가한다.

## 초안 저장

**사용자 승인을 요청하기 전에** 채운 초안을 로컬에 저장한다.

- 경로: `.local/claude/prs/<YYYYMMDD>-pr-<이슈번호>.md` (이슈 번호가 없으면 제목 slug)
- 내용: PR 제목 / 라벨 / 채운 템플릿 본문

```bash
mkdir -p .local/claude/prs
ISSUE_NO="12"
cat > ".local/claude/prs/$(date +%Y%m%d)-pr-${ISSUE_NO}.md" << 'EOF'
# <PR 제목>

라벨: <라벨>

<채워진 템플릿 내용>
EOF
```

## PR 생성 명령

본문은 특수문자, 마크다운 이스케이프 오류를 막기 위해 임시 파일로 작성 후 `--body-file`로 전달한다.

```bash
BODY_FILE="$(mktemp)"
cat > "$BODY_FILE" << 'EOF'
<채워진 템플릿 내용>
EOF

gh pr create \
  --title "<type>: <제목>" \
  --label <라벨> \
  --base <base> \
  --body-file "$BODY_FILE"

rm "$BODY_FILE"
```

생성 완료 후 반환된 PR URL을 사용자에게 출력한다.

## 주의사항

- base는 `develop`이다. `main`으로 보내는 건 `hotfix/*`와 BE 파트장의 `develop` -> `main` 배포 PR뿐이므로, 그 외에는 사용자에게 반드시 확인한다.
- PR 생성 후 CodeRabbit 코멘트를 모두 처리(반영 또는 사유 답글)하고, 코드를 작성한 세션과 분리된 새 세션이나 서브 에이전트에서 `/review-be`로 자체 리뷰하도록 안내한다.
- 병합 조건: CI(`spotlessCheck`, `build`) 통과, 모든 리뷰 대화 Resolve, CodeRabbit 리뷰와 자체 리뷰 완료. `develop` -> `main` 배포 PR은 `develop`에서 이미 리뷰했으므로 자체 리뷰를 생략한다. 사람 승인은 강제하지 않는다.
- 긴급 `hotfix/*` -> `main` PR도 병합 조건은 같다. 병합 전에 디스코드에 장애 내용과 수정 내용을 알리고, 확인을 기다리지 않고 병합할 수 있다.
- 병합은 위 조건을 채운 뒤 **PR 작성자**가 한다(`develop` -> `main` 배포 PR은 BE 파트장). `develop` 대상 PR은 Squash merge, `develop` -> `main` 배포 PR은 Merge commit으로 한다.
