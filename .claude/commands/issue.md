# 📄 GitHub Issue 생성 커맨드

## 사용법

```
/issue <작업 내용을 간단히 설명>
```

## 동작 순서

1. `$ARGUMENTS`로 전달된 설명을 바탕으로 작업 내용과 이슈 종류(Feature / Bug / Refactor / Chore)를 파악한다. 애매하면 사용자에게 묻는다.
2. 종류에 맞는 아래 템플릿을 채워 초안을 작성한다.
3. **사용자 승인을 받기 전에** 초안을 `.local/claude/issues/`에 md로 저장한다. (아래 `## 초안 저장` 참고)
4. 사용자에게 초안을 보여주고 "생성할까요?" 라고 확인을 요청한다.
5. 사용자가 확인하면 `gh issue create`를 실행하고 생성된 이슈 URL을 출력한다.
6. 수정 요청이 있으면 해당 항목을 수정한 뒤, 수정된 초안을 다시 저장하고 확인을 요청한다.

## 종류별 제목 접두어와 라벨

저장소의 Issue Forms(`.github/ISSUE_TEMPLATE/*.yml`)와 같은 규칙이다.

| 종류 | 제목 | 라벨 |
|------|------|------|
| Feature | `[Feat] 제목` | `feat` |
| Bug | `[Bug] 제목` | `fix` |
| Refactor | `[Refactor] 제목` | `refactor` |
| Chore | `[Chore] 제목` | `chore` |

- 공통 영역(`global/`, Entity, Flyway, API Spec)에 영향이 있으면 `shared-change` 라벨을 추가한다.
- 작업 시작 전에 이슈를 만들고 본인을 Assign한다(`--assignee @me`).

## 이슈 템플릿

### Feature

```markdown
### 기능 설명
<!-- 무엇을, 왜 만드는지 -->

### 작업 목록
- [ ]
- [ ]

### 관련 API / 화면
<!-- 노션 API 명세 링크, 피그마 링크 -->

### 완료 조건
<!-- 어떤 상태가 되면 완료인지 -->

### 참고 사항
```

### Bug

```markdown
### 버그 설명

### 재현 방법
1.
2.

### 기대 동작

### 실제 동작 / 에러 로그

### 환경
<!-- dev/prod, 관련 API, 발생 시각 -->
```

### Refactor / Chore

```markdown
### 작업 배경
<!-- 왜 필요한지 -->

### 작업 내용
- [ ]

### 영향 범위
<!-- 공통 영역에 영향이 있으면 shared-change 라벨 -->
```

## 각 항목 작성 규칙

- 작업 목록은 실제 구현 단위로 3~5개 작성한다. 너무 크면 이슈를 나눈다(PR 하나 = 이슈 하나, 400줄 이내 권장).
- API를 다루면 URI를 컨벤션대로 적는다. 예: `GET /api/v1/support-programs/{supportProgramId}`
- 비어 있는 항목은 `없음`으로 쓴다.

## 초안 저장

**사용자 승인을 요청하기 전에** 채운 초안을 로컬에 저장한다. (이슈 번호는 아직 없으므로 제목 slug 사용)

- 경로: `.local/claude/issues/<YYYYMMDD>-issue-<slug>.md`
- `slug`: 이슈 제목을 소문자 영문/숫자/하이픈으로 정리한 값 (예: `지원사업 목록 조회 API` -> `support-program-list-api`)
- 내용: 이슈 제목 / 라벨 / 채운 템플릿 본문

```bash
mkdir -p .local/claude/issues
SLUG="support-program-list-api"
cat > ".local/claude/issues/$(date +%Y%m%d)-issue-${SLUG}.md" << 'EOF'
# <이슈 제목>

라벨: <라벨>

<채워진 템플릿 내용>
EOF
```

## 이슈 생성 명령

본문은 특수문자, 마크다운 이스케이프 오류를 막기 위해 임시 파일로 작성 후 `--body-file`로 전달한다.

```bash
BODY_FILE="$(mktemp)"
cat > "$BODY_FILE" << 'EOF'
<채워진 템플릿 내용>
EOF

gh issue create \
  --title "[Feat] <제목>" \
  --label feat \
  --assignee @me \
  --body-file "$BODY_FILE"

rm "$BODY_FILE"
```

생성 완료 후 반환된 이슈 URL을 사용자에게 출력한다.
