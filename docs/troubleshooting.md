# 배포 후 발견한 두 가지 오류

[README](../README.md) · [시스템 구조와 ERD](architecture.md)

## 1. 로그아웃은 204인데 같은 토큰으로 갱신이 됐다

**재현** — 새로 로그인하여 받은 Refresh Token으로 로그아웃을 두 번 호출한 뒤, 같은 토큰으로 갱신을 요청했습니다.

| 요청 순서 | 수정 전 | 수정 후 |
|---|---|---|
| 첫 로그아웃 | 204 | 204 |
| 같은 요청 반복 | 204 | 204 |
| 기존 토큰으로 갱신 | 200 | 401 |

**원인 추적** — DB에서 세션 폐기 시각이 먼저 기록되고 4초 뒤 토큰 사용 시각이 갱신됐습니다. 로그아웃 처리에서 세션을 찾고 폐기하는 과정은 동작했습니다. 문제는 갱신 코드가 폐기된 세션을 계속 받아들였다는 점입니다. 요청 경로를 열어 둔 Security 설정만으로는 이 동작을 설명할 수 없었습니다.

**수정** — 세션 잠금을 얻은 직후 세션이 없거나 비활성 상태라면 갱신을 중단합니다. 유효할 때만 토큰 사용 이력을 조회합니다. 컨트롤러는 갱신 실패를 401로 반환합니다.

- [RefreshSessionTest](../src/test/java/com/github/cjfwls2639/fastingtracker/RefreshSessionTest.java)에서 반복 로그아웃, 이전 토큰 재사용, 다른 기기의 세션 유지를 확인합니다.
- [RefreshGuardTest](../src/test/java/com/github/cjfwls2639/fastingtracker/service/RefreshGuardTest.java)에서는 세션이 없을 때 토큰 잠금 조회까지 진행하지 않는지 확인합니다.

```powershell
.\gradlew.bat test --tests "*RefreshSessionTest" --tests "*RefreshGuardTest"
```

## 2. 로컬 테스트는 성공했지만 배포 후 Google 로그인이 502를 반환했다

**관찰** — 빈 본문과 잘못된 ID 토큰이 모두 같은 502로 실패했습니다. 요청 내용과 관계없이 실패해 서버 시작 로그와 Flyway 이력을 확인했습니다.

```sql
SELECT version, type, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

기존 DB의 V1은 `BASELINE / 1`, V2는 `SQL / 0`이었습니다. 기존 `users` 테이블에는 `google_sub`가 없었고 비밀번호도 계속 필수였습니다. V2가 MySQL 테이블명과 열 이름을 작은따옴표로 감싸고 있었습니다.

**수정** — [V2 마이그레이션](../src/main/resources/db/migration/V2__add_google_login.sql)의 식별자에 백틱을 사용했습니다. 재배포 후 V2가 `SQL / 1`로 기록됐습니다. `POST /login/google`은 빈 JSON 객체에 400, 잘못된 ID 토큰에 401을 반환했습니다. 유효한 로그인은 이후 Android 실기기에서 별도로 확인했습니다.

**재발 방지** — H2 테스트로 운영 MySQL의 마이그레이션 문법까지 확인할 수 없습니다. 변경할 때는 빈 MySQL에 처음부터 적용하는 경우와 기존 버전에서 올리는 경우를 분리해 확인합니다. 실패 이력이 남으면 실제 테이블에 일부 변경이 적용됐는지 먼저 조사합니다. 운영 환경에서 이미 성공한 버전의 수정은 새 버전 파일로 진행합니다.

## 단식 시간이 겹치는 경우를 테스트로 고정하기

[FastingBoundaryTest](../src/test/java/com/github/cjfwls2639/fastingtracker/FastingBoundaryTest.java)는 두 요청을 동시에 시작해 진행 중인 단식이 하나만 남는지 검사합니다. 여기에는 다음 경계도 포함됩니다.

| 입력 | 기대 결과 |
|---|---|
| 이전 단식이 끝나기 전에 다음 단식 시작 | 거절 |
| 이전 단식 종료 시각과 다음 시작 시각이 같음 | 허용 |
| 다음 날 0시 정각에 시작 | 다음 날짜에만 포함 |
| 미래 시각으로 종료 | 기존 진행 상태 유지 |

```powershell
.\gradlew.bat test --tests "*FastingBoundaryTest" --tests "*RecordOwnershipTest"
```

이 테스트는 H2를 사용합니다. 실제 운영 환경의 동시 처리량이나 잠금 대기 시간은 측정하지 않았습니다.
