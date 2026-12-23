# Fasting Tracker의 요청 흐름과 데이터 모델

[API와 실행 방법](../README.md) · [문제가 발생한 지점](troubleshooting.md)

## 앱에서 데이터베이스까지

```mermaid
flowchart TD
    UI["Android · Compose"] --> NET["Retrofit / OkHttp"]
    UI --> TIMER["타이머 서비스"]
    TIMER --> DISPLAY["알림 · 위젯"]
    NET -->|"HTTPS"| AUTH["Spring Security / JWT"]
    AUTH --> CTRL["Controller"]
    CTRL --> SVC["Service · 트랜잭션"]
    SVC --> REPO["Spring Data JPA"]
    REPO --> SQL[("MySQL")]
    FLY["Flyway · 서버 기동 시"] --> SQL
```

서버가 진행 중인 단식의 시작 시각을 보관합니다. 앱은 이 값을 기준으로 경과 시간을 계산합니다. 화면을 다시 열 때마다 새 타이머를 시작하거나 매초 서버로 쓰기 요청을 보낼 필요가 없습니다.

## 단식 시작이 두 번 도착하는 경우

처음 단식을 시작하는 사람에게는 잠글 단식 행이 없습니다. 두 요청이 동시에 “진행 중인 단식이 없다”고 판단하면 각각 새 행을 만들 수 있습니다. 그래서 두 요청이 공통으로 찾을 수 있는 **사용자 행**을 잠급니다.

```mermaid
sequenceDiagram
    participant A as 시작 요청 A
    participant D as DB
    participant B as 시작 요청 B
    A->>D: 사용자 행 잠금 획득
    B->>D: 같은 사용자 행 잠금 요청
    Note right of D: B 대기
    A->>D: 진행 중인 단식과 이전 종료 시각 확인
    A->>D: 새 단식 저장 후 커밋
    D-->>B: 잠금 획득
    B->>D: 진행 중인 단식 재조회
    D-->>B: A가 만든 단식 존재
    Note over B: 중복 시작 거절
```

[UserRepository](../src/main/java/com/github/cjfwls2639/fastingtracker/repository/UserRepository.java)의 `findForAccountUpdate`는 `PESSIMISTIC_WRITE`를 사용합니다. [FastingSessionService](../src/main/java/com/github/cjfwls2639/fastingtracker/service/FastingSessionService.java)의 시작·종료·수정·삭제가 같은 순서로 잠금을 얻습니다.

이 규칙은 서비스 경로에서 보장합니다. DB에 직접 쓰거나 다른 경로에서 잠금을 건너뛰면 같은 보장을 받지 못합니다. 한 사용자의 쓰기 요청은 차례로 진행되므로 잠금 구간이 길어지면 대기 시간도 늘어납니다.

## ERD

[Flyway V1부터 V3까지](../src/main/resources/db/migration)를 모두 반영한 MySQL 구조입니다. 식사와 단식은 서로 독립적으로 사용자에게 속합니다.

```mermaid
erDiagram
    users ||--o{ meal : records
    users ||--o{ fasting_session : starts
    users ||--o{ refresh_sessions : owns
    refresh_sessions ||--o{ refresh_tokens : issues
    users {
        bigint id PK
        varchar email UK
        varchar nickname
        varchar password "nullable"
        varchar google_sub UK "nullable"
    }
    meal {
        bigint id PK
        bigint user_id FK
        datetime ended_at "nullable"
        enum meal_type "nullable"
        varchar menu "nullable"
        varchar memo "nullable"
    }
    fasting_session {
        bigint id PK
        bigint user_id FK
        datetime start_time
        datetime end_time "nullable"
    }
    refresh_sessions {
        bigint id PK
        bigint user_id FK
        datetime expires_at
        datetime revoked_at "nullable"
    }
    refresh_tokens {
        bigint id PK
        bigint session_id FK
        varchar token_hash UK
        datetime used_at "nullable"
    }
```

| 기준 | 결정과 영향 |
|---|---|
| 시간 | `end_time IS NULL`은 진행 중인 단식입니다. 시작 시각 기준으로 조회하며 종료일 다음 날 0시는 제외합니다. 12월 23일 23시부터 24일 7시까지의 단식은 23일 조회에 포함됩니다. |
| 계정 | 이메일에는 고유 제약이 있습니다. Google 전용 계정은 비밀번호가 없을 수 있고 이메일 전용 계정은 `google_sub`가 없습니다. 연결한 계정은 같은 사용자 ID로 기록을 읽습니다. |
| 탈퇴 | [AccountDeletionService](../src/main/java/com/github/cjfwls2639/fastingtracker/service/AccountDeletionService.java)가 본인 확인 후 식사·단식을 지우고 사용자를 삭제합니다. MySQL의 V3 외래 키가 해당 세션과 토큰을 연쇄 삭제합니다. |

## 로그인 수명과 로그아웃

- 이메일 계정은 BCrypt로 비밀번호를 대조합니다. 기존 이메일 계정에 Google을 연결할 때는 검증한 Google 정보와 기존 비밀번호를 함께 확인합니다. 반대 방향의 첫 비밀번호 설정에는 일회성 챌린지와 Google 재인증을 사용합니다.
- 로그인마다 갱신 세션을 만듭니다. Access Token은 1시간 유효한 JWT입니다. Refresh Token은 무작위로 생성하고 DB에는 SHA-256 해시를 저장합니다.
- [AuthTokenService](../src/main/java/com/github/cjfwls2639/fastingtracker/service/AuthTokenService.java)는 세션을 잠그고 활성 상태를 확인합니다. 정상 갱신 시 이전 토큰의 사용 시각을 남기고 새 토큰을 발급하며 만료를 갱신 시점에서 30일 뒤로 연장합니다. 세션 시각은 UTC 기준입니다.
- 교체된 토큰을 다시 보내면 해당 세션을 폐기합니다. 다른 기기의 별도 세션은 유지합니다. Android에서 여러 요청이 동시에 401을 받으면 갱신을 한 번씩 차례로 처리하고 이미 발급된 새 토큰을 재사용합니다.
- 로그아웃은 이후 갱신을 막습니다. 이미 발급된 Access Token은 계정이 남아 있는 동안 만료 전까지 유효할 수 있습니다. 탈퇴한 계정은 [인증 필터](../src/main/java/com/github/cjfwls2639/fastingtracker/jwt/JwtAuthenticationFilter.java)에서 사용자 존재 여부를 확인합니다.

첫 비밀번호 설정용 챌린지는 서버 메모리에 보관합니다. 서버 재시작이나 다중 인스턴스 환경에서는 챌린지 공유를 별도로 고려해야 합니다.
