# ERD

Flyway 마이그레이션(`src/main/resources/db/migration`)이 바뀌는 PR에서 이 문서도 같이 수정합니다.

- 테이블: snake_case 단수형
- PK: `id`, FK: `{참조테이블}_id`
- 모든 테이블은 `created_at`, `updated_at`을 가집니다 (BaseEntity).

```mermaid
erDiagram
    %% 첫 마이그레이션이 추가되면 테이블을 그립니다.
```
