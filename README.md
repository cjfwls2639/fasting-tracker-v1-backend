# Fasting Tracker API

식사와 단식 기록을 관리하는 Spring Boot API입니다.

## 로컬 실행

1. [`.env.example`](.env.example)을 `.env`로 복사하고 MySQL 접속 정보를 설정합니다.
2. `JWT_SECRET`에 무작위 32바이트를 Base64로 인코딩한 값을 넣습니다.
3. `docker compose up -d --build`로 실행합니다. API는 [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html)에서 확인할 수 있습니다.

테스트는 JDK 21에서 `./gradlew test`로 실행합니다.

[구조 및 데이터 모델](docs/architecture.md) · [문제 해결 기록](docs/troubleshooting.md)
