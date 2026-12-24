# ERD

Flyway 마이그레이션(`src/main/resources/db/migration`)이 바뀌는 PR에서 이 문서도 같이 수정합니다.

- 테이블: snake_case 단수형
- PK: `id`, FK: `{참조테이블}_id`
- 모든 테이블은 `created_at`, `updated_at`을 가집니다 (BaseEntity).

```mermaid
erDiagram
    user ||--o{ user_agreement : "동의"

    user {
        bigint id PK
        varchar email UK
        varchar password "NULL 허용 (카카오 회원), BCrypt 해시"
        varchar name "NULL 허용"
        date birth_date "NULL 허용"
        varchar role "USER, ADMIN"
        datetime created_at
        datetime updated_at
    }

    user_agreement {
        bigint id PK
        bigint user_id FK "UK(user_id, type, version)"
        varchar type "PRIVACY_POLICY"
        varchar version "약관 버전"
        datetime agreed_at "동의 시각"
        datetime created_at
        datetime updated_at
    }
```
