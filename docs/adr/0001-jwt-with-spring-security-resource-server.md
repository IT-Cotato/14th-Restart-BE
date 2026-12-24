# 0001. JWT 처리에 Spring Security Resource Server 사용

- 상태: 채택
- 날짜: 2026-12-24
- 관련 이슈/PR: #3, #4

## 배경

인증은 JWT(Access/Refresh)로 하기로 정했습니다(`docs/convention.md`). Access Token을 발급하고 검증할 라이브러리와, 요청마다 토큰을 확인할 필터가 필요합니다.

## 결정

`spring-boot-starter-security-oauth2-resource-server`를 씁니다. 서명은 HS256이고, 키는 `JWT_SECRET` 환경 변수로 주입합니다.

- 토큰 추출과 인증은 기본 Bearer 토큰 필터에 맡깁니다.
- 만료 검증기는 직접 둡니다. 만료(`AUTH_EXPIRED_TOKEN`)와 위조(`AUTH_INVALID_TOKEN`)를 구분해야 하고, `Clock` 빈으로 테스트에서 시각을 고정하기 위해서입니다.
- 만료 허용 오차는 두지 않습니다. 발급과 검증을 같은 서버가 합니다.

## 대안

| 대안 | 장점 | 단점 |
| --- | --- | --- |
| jjwt + 직접 만든 필터 | 예제가 많고 구조가 단순함 | 필터와 예외 처리를 직접 유지해야 하고, 버전을 따로 관리해야 함 |
| 비대칭 키(RS256) | 검증하는 쪽이 서명 키를 몰라도 됨 | 발급과 검증을 한 서버가 해서 이점이 없고 키 관리가 늘어남 |

## 결과 (트레이드오프)

- 직접 짜는 보안 코드가 줄고, 버전은 Spring Boot가 관리합니다.
- 컨트롤러에서는 `@AuthenticationPrincipal Jwt jwt`의 subject로 회원 ID를 얻습니다.
- 서명 키를 바꾸면 이미 발급된 Access Token이 모두 무효가 됩니다.
- 로그아웃해도 발급된 Access Token은 만료될 때까지(최대 30분) 유효합니다.
