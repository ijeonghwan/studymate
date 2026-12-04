# DB 설계

MySQL 8.4 / utf8mb4. 실제 실행 스키마는 `src/main/resources/schema.sql`입니다.
MyBatis SQL은 `src/main/resources/mapper/`의 XML에 있습니다.

```mermaid
erDiagram
    MEMBERS ||--o{ STUDY_RECORDS : writes
    SUBJECTS ||--o{ STUDY_RECORDS : categorizes
    MEMBERS ||--o{ POSTS : writes
    MEMBERS ||--o{ COMMENTS : writes
    POSTS ||--o{ COMMENTS : contains
    MEMBERS {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar nickname
        int daily_goal_minutes
        timestamp created_at
    }
    SUBJECTS {
        bigint id PK
        varchar name UK
        varchar description
    }
    STUDY_RECORDS {
        bigint id PK
        bigint member_id FK
        bigint subject_id FK
        date study_date
        int minutes
        int focus_level
        varchar memo
        timestamp created_at
    }
    POSTS {
        bigint id PK
        bigint member_id FK
        varchar title
        varchar content
        timestamp created_at
    }
    COMMENTS {
        bigint id PK
        bigint post_id FK
        bigint member_id FK
        varchar content
        timestamp created_at
    }
```

모든 열은 NOT NULL입니다. subjects.id는 고정 샘플 ID이며 나머지 PK는 AUTO_INCREMENT입니다.

| 테이블 | 상세 |
|---|---|
| members | username VARCHAR(30) UNIQUE, password_hash VARCHAR(100), nickname VARCHAR(40), daily_goal_minutes INT CHECK 1~1440 |
| subjects | name VARCHAR(50) UNIQUE, description VARCHAR(200) |
| study_records | study_date DATE, minutes INT CHECK 1~1440, focus_level INT CHECK 1~5, memo VARCHAR(1000) |
| posts | title VARCHAR(120), content VARCHAR(5000) |
| comments | content VARCHAR(1000), post_id FK |

- 회원/과목/기록을 분리하고 과목명과 닉네임은 조회할 때 JOIN합니다. 비밀번호는 BCrypt 해시만 저장합니다.
- `study_records(member_id, study_date)` 인덱스로 본인 기간 조회를 지원합니다.
- `comments(post_id, id)` 인덱스로 게시글별 댓글 페이징을 지원합니다.
- MySQL 외래 키에 필요한 인덱스는 DB가 생성합니다. PK/UNIQUE도 인덱스입니다.
- 회원 삭제 시 그 회원의 기록·게시글·댓글을 연쇄 삭제합니다.
- 게시글 삭제 시 타인의 댓글을 포함한 모든 하위 댓글을 연쇄 삭제합니다.
- 과목은 기록의 참조 무결성을 유지하며 수정/삭제 API는 제공하지 않습니다.
- 데이터가 없어도 동작하며 과목 8개만 초기 등록합니다. 실제 사용자나 가짜 계정은 포함하지 않습니다.
