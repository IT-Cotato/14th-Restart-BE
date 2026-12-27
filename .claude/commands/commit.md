# 📄 Git Commit 커맨드

## 사용법

```
/commit
```

- 인자 없이 실행하면 현재 변경사항을 분석해 커밋 메시지를 제안한다.

## 동작 순서

1. `git status`와 `git diff` (staged + unstaged)를 실행해 변경사항 전체를 파악한다.
2. 변경된 파일과 내용을 분석해 커밋 타입과 한글 메시지를 결정한다.
3. 현재 브랜치명에서 이슈 번호를 추출한다. (예: `feature/#12-support-program-list` -> `#12`) 없으면 사용자에게 확인한다.
4. 스테이징되지 않은 파일이 있으면 어떤 파일을 포함할지 사용자에게 먼저 확인한다.
5. **사용자 승인을 받기 전에** 커밋 메시지 초안을 `.local/claude/commits/`에 md로 저장한다. (아래 `## 초안 저장` 참고)
6. 아래 형식으로 커밋 메시지를 제안하고 승인을 받은 뒤 커밋한다.

## 커밋 메시지 형식

[Conventional Commits](https://www.conventionalcommits.org/) 기반이다.

```
<type>: <제목> (#이슈번호)

- 본문 (선택, 무엇을 왜 바꿨는지)
```

- type은 영문 소문자, 제목과 본문은 한글로 쓴다.
- 제목은 50자 이내, 마침표를 찍지 않는다.
- 하나의 커밋에는 하나의 논리적 변경만 담는다. 빌드가 깨지는 중간 상태의 커밋은 피한다.

### 타입 선택 기준

| 타입 | 사용 시점 |
|------|----------|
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

### 예시

```
feat: 지원사업 목록 조회 API 추가 (#12)

- 지역/업종 필터 추가
- 신청기간 파싱 실패 시 마감일 null 처리
```

```
fix: 일정 수정 시 종료일 검증 누락 수정 (#27)
```

## 초안 저장

**사용자 승인을 받기 전에** 커밋 메시지 초안을 로컬에 저장한다. (커밋 해시는 아직 없으므로 메시지 slug 사용)

- 경로: `.local/claude/commits/<YYYYMMDD>-commit-<slug>.md`
- `slug`: 커밋 메시지를 소문자 영문/숫자/하이픈으로 정리한 값 (예: `feat: 지원사업 목록 조회 API 추가` -> `support-program-list-api`)
- 내용: 커밋 메시지 / 포함할 파일 목록

```bash
mkdir -p .local/claude/commits
SLUG="support-program-list-api"   # 커밋 메시지를 소문자 영문/숫자/하이픈으로 정리한 값
cat > ".local/claude/commits/$(date +%Y%m%d)-commit-${SLUG}.md" << 'EOF'
# <type>: <제목> (#이슈번호)

## 포함 파일
- <파일 1>
- <파일 2>
EOF
```

## 주의사항

- 커밋하면 pre-commit 훅이 스테이징된 Java 파일에 Spotless 포맷을 자동 적용한다.
  같은 파일에 스테이징하지 않은 변경이 섞여 있으면 훅이 커밋을 멈추므로, 파일 단위로 모두 스테이징하거나 나머지를 치운 뒤 커밋한다.
- `--no-verify`로 훅을 건너뛰지 않는다. 건너뛰어도 CI의 `spotlessCheck`에서 다시 걸린다.
- `.env`, 시크릿, 비밀번호가 포함된 파일은 절대 커밋하지 않는다.
- 공통 영역(`global/`, Entity, Flyway 마이그레이션, API Spec) 변경은 기능 변경과 커밋을 나눈다. PR 분리는 권장이며 기준은 `docs/convention.md`를 따른다.
- 관련 없는 변경사항이 섞여 있으면 분리 커밋을 제안한다.
