# Fasting Tracker · Spring Boot API

식사와 단식을 따로 기록하는 Android 앱의 서버입니다. 식사를 과거 시각으로 추가해도 진행 중인 단식이 자동으로 끝나지 않습니다. 사용자가 직접 시작하고 종료한 구간을 보존합니다.

[Android 앱](https://github.com/cjfwls2639/fasting-tracker-v1-android) · [시스템 구조와 ERD](docs/architecture.md) · [장애 분석과 재현](docs/troubleshooting.md) · [자동 테스트](src/test/java/com/github/cjfwls2639/fastingtracker)

**Java 21 · Spring Boot 4.1 · Spring Security · Spring Data JPA · MySQL · Flyway · Docker**

## 설계에서 중요했던 세 가지 질문

| 질문 | 처리 방식 | 검증 코드 |
|---|---|---|
| 첫 단식 시작 요청이 동시에 두 번 오면? | 항상 존재하는 사용자 행을 먼저 잠급니다. 다음 요청은 앞선 트랜잭션이 끝난 뒤 진행 중인 단식을 다시 확인합니다. | [동시 시작과 시간 경계](src/test/java/com/github/cjfwls2639/fastingtracker/FastingBoundaryTest.java) |
| 로그아웃한 기기가 토큰을 다시 보내면? | 사용 이력보다 세션의 만료·폐기 상태를 먼저 확인합니다. 이미 교체한 토큰의 재사용은 해당 세션을 폐기합니다. | [갱신과 로그아웃](src/test/java/com/github/cjfwls2639/fastingtracker/RefreshSessionTest.java) |
| 다른 사람의 기록 ID를 알아내면? | 인증에서 가져온 사용자 ID와 기록 ID를 함께 조회합니다. 타인의 기록을 수정하거나 삭제할 수 없는지 검사합니다. | [기록 소유권](src/test/java/com/github/cjfwls2639/fastingtracker/RecordOwnershipTest.java) |

## API 빠른 안내

| 동작 | 요청 |
|---|---|
| 가입·내 정보 | `POST /users` · `GET /users/me` |
| 이메일·Google 로그인 | `POST /login` · `POST /login/google` |
| 기존 계정 연결 | `POST /login/google/link` |
| Google 계정에 첫 비밀번호 설정 | `POST /users/me/password/challenge` → `POST /users/me/password` |
| 갱신·로그아웃 | `POST /auth/refresh` · `POST /auth/logout` |
| 재인증 후 탈퇴 | Google 확인 시 `POST /users/me/verify-google` · 최종 `POST /users/me/delete` |
| 식사 | `GET·POST /meals` · `GET·PUT·DELETE /meals/{id}` |
| 단식 시작·현재 상태·종료 | `POST /fasting-sessions` · `GET /fasting-sessions/current` · `PUT /fasting-sessions/current/end` |
| 단식 이력·수정·삭제 | `GET /fasting-sessions` · `PUT·DELETE /fasting-sessions/{id}` |

로그인 응답의 `token`을 `Authorization: Bearer <token>`으로 보냅니다. `refreshToken`은 갱신·로그아웃 요청 본문에 넣습니다. 진행 중인 단식이 없을 때 현재 상태 조회는 `409`를 반환합니다.

## 실행과 검증

**테스트만 실행**하려면 JDK 21로 저장소 최상위에서 실행합니다. 테스트는 H2를 사용합니다.

```powershell
.\gradlew.bat test
.\gradlew.bat bootJar -x test
```

Linux와 macOS에서는 `bash ./gradlew test`를 사용합니다. [CI](.github/workflows/ci.yml)는 main 푸시와 main 대상 PR에서 테스트 후 실행 가능한 JAR를 빌드합니다.

**로컬 API 실행**에는 Docker Compose를 사용합니다.

아래 PowerShell 코드는 .env가 없을 때 [.env.example](.env.example)을 복사하고 무작위 32바이트를 Base64로 인코딩해 `JWT_SECRET`에 넣습니다. 기존 파일은 유지합니다.

```powershell
if (!(Test-Path .env)) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $key = [Convert]::ToBase64String($bytes)
    (Get-Content .env.example) -replace '^JWT_SECRET=.*$', "JWT_SECRET=$key" |
        Set-Content -Encoding ascii .env
}
```

파일에서 `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`에 로컬 전용 값을 설정합니다. 일반 사용자와 root를 구분합니다. 기존 파일이면 `JWT_SECRET` 설정도 확인합니다. `.env`는 커밋하지 않습니다.

```powershell
docker compose up -d --build
docker compose ps
docker compose logs --tail 50 app
```

개발용 [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html)에서 가입 → 로그인 → 내 정보 조회를 확인합니다. 호스트에서 MySQL은 `127.0.0.1:3307`로 연결합니다. 종료할 때 `docker compose down`을 사용하면 이름이 지정된 DB 볼륨이 유지됩니다.

## 실행 환경별 차이

- `dev`는 Hibernate `update`를 사용하고 Flyway는 기본적으로 꺼져 있습니다. 제공된 [Compose 설정](compose.yaml)은 이 구성을 사용합니다.
- Railway 배포에서는 `prod`와 `SPRING_FLYWAY_ENABLED=true`를 사용해 마이그레이션 후 Hibernate `validate`로 확인했습니다. `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`은 외부에서 주입합니다. 운영 프로필은 Swagger UI를 비활성화합니다.
- Google 로그인과 연결에는 Android 앱과 같은 웹 OAuth 클라이언트 ID가 필요합니다. 서버 환경 변수 `GOOGLE_CLIENT_ID`로 설정합니다. 기본 Compose에는 전달 항목이 없으므로 필요할 때 `app.environment`에 추가합니다.
- 기존 테이블이 있는 DB에 처음 Flyway를 쓸 때는 실제 구조와 V1을 먼저 대조합니다. [적용 순서와 V2 실패 사례](docs/troubleshooting.md)를 참고하세요.

## V1의 범위

식사와 단식은 서버에 저장하고 앱에서 조회합니다. 서버 기록은 한국 시각을 전제로 처리합니다. 오프라인 동기화와 시간대 이동은 지원하지 않습니다. H2에서 검증한 동시성 테스트와 MySQL 부하 검증은 구분합니다.
