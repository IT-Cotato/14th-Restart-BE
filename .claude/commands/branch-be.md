# 📄 브랜치 생성 커맨드

## 사용법

```
/branch-be <이슈번호> <설명>
```

예시: `/branch-be 12 support-program-list`

## 동작 순서

1. `$ARGUMENTS`에서 이슈번호와 설명을 파싱한다. 설명은 영문 소문자 kebab-case로 바꾼다.
2. 브랜치 타입을 선택하도록 사용자에게 묻는다.
3. 브랜치명을 조합하고 확인을 요청한다.
4. 확인 후 아래 순서로 명령을 실행한다. `hotfix`만 `main`에서, 나머지는 `develop`에서 만든다.
   - `git fetch origin <기준 브랜치>`: 최신 상태 동기화
   - `git switch -c <브랜치명> origin/<기준 브랜치>`: 로컬 브랜치 생성
   - `git push -u origin <브랜치명>`: 원격 브랜치 생성 및 추적 설정
5. 완료 후 생성된 브랜치명을 출력한다.

## 브랜치 명명 규칙

```
<type>/#<이슈번호>-<짧은-설명>
```

### 타입 선택 기준

| 타입 | 사용 시점 | 기준 브랜치 | 병합 대상 |
|------|----------|------------|----------|
| `feature` | 기능 개발 | `develop` | `develop` |
| `fix` | 버그 수정 | `develop` | `develop` |
| `refactor` | 동작 변경 없는 코드 개선 | `develop` | `develop` |
| `chore` | 빌드, 설정, 의존성 | `develop` | `develop` |
| `docs` | 문서 | `develop` | `develop` |
| `hotfix` | 운영 긴급 수정 | `main` | `main`, `develop` |

### 예시

```
feature/#12-support-program-list
fix/#27-schedule-date-validation
hotfix/#40-login-500-error
```

## 실행 명령 예시

```bash
git fetch origin develop
git switch -c feature/#12-support-program-list origin/develop
git push -u origin feature/#12-support-program-list
```

## 주의사항

- `main`, `develop`에는 직접 push하지 않는다. 항상 브랜치를 만들어 PR로 병합한다.
- 작업 중에도 `develop` 변경을 자주 반영해 오래된 브랜치를 피한다.
