# ADR (Architecture Decision Record)

기술 선택이나 여러 도메인에 영향을 주는 설계 결정과 그 이유를 남깁니다.

- 파일명: `{4자리 순번}-{kebab-case 제목}.md` (예: `0001-common-response-format.md`)
- 템플릿: [0000-template.md](0000-template.md)
- 상태: `제안` / `채택` / `폐기` / `대체됨`
- 결정이 나면 바로 씁니다.
- 결정을 바꿀 때는 기존 ADR을 수정하지 않고 새 ADR을 쓴 뒤, 기존 ADR의 상태를 `대체됨`으로 바꿉니다.

## 목록

| 번호 | 제목 | 상태 |
| --- | --- | --- |
| [0001](0001-jwt-with-spring-security-resource-server.md) | JWT 처리에 Spring Security Resource Server 사용 | 채택 |
