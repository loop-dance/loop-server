# LOOP 서버

JDK(17 이상)와 Docker만 있으면 된다. Java 25는 Gradle이 받는다.

```sh
docker compose up -d --wait   # 내 PC의 DB
./gradlew bootRun             # 켜기. http://localhost:8080/actuator/health 가 UP이면 켜진 것이다. Swagger는 SecurityConfig를 만들어 열기 전까지 401이다
./gradlew test --tests '*LoopApplicationTest'   # 만드는 동안. 그 테스트만 돌린다
./gradlew check               # PR을 올리기 전에. 코드 모양을 고치고 모든 검사를 돌린다
docker compose down -v        # DB를 비우고 처음부터
```

| 폴더 | 들어 있는 것 |
| --- | --- |
| `domain/{도메인}` | 기능. `controller`, `service`, `repository`, `entity`, `dto`, `error`, `client` |
| `global` | 모든 도메인이 함께 쓰는 설정, 보안, 예외, 로그 |
| `resources/db/migration` | 테이블을 바꾸는 SQL |
| `resources/db/sample` | 예제 데이터. local과 dev에서 켤 때마다 다시 들어간다. 테이블을 바꾸면 함께 고친다 |

서버에 넣을 환경변수는 `.env.example`에 있다. 환경변수를 더하면 거기에도 이름을 더한다.
