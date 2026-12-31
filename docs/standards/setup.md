---
date: 2026-12-31
notion: https://app.notion.com/p/445f422435118173811ed73729b9b37c
---

# Spring 프로젝트 설정

기본 프로젝트의 설정이다. 기본 프로젝트는 공통 설정과 견본 기능을 미리 만들어 둔 코드로, 지금 `develop`에는 빌드 설정과 빈 앱만 있고, 공통 코드와 견본 기능은 [빼기 전 커밋 `37fbccb`](https://github.com/loop-dance/loop-server/tree/37fbccb6568545a11e6226336ebbdf126ea582d1)에 있다. 기능을 개발할 때는 기본 프로젝트의 설정을 그대로 쓰고, 설정이나 라이브러리를 추가할 때 읽는다. 로컬 DB와 서버 실행은 [Docker 사용 규칙](https://app.notion.com/p/Docker-445f4224351181648137c59aa90f6003)을 따른다.

## 결정

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| Java와 Spring Boot | Java 25(Temurin), Spring Boot 4.2.1. 공개 전후(1/10~1/23)에는 보안 패치 외에 버전을 올리지 않는다 | 후보 버전 가운데 무료 지원 기간이 가장 길게 남아 있다. [ADR](../adr/0010-java-and-boot-version.md) |
| 웹 서버 | Spring MVC를 쓰고 가상 스레드(Java가 관리하는 가벼운 스레드)는 켜지 않는다 | JPA와 그대로 맞는다. [ADR](../adr/0045-spring-mvc.md) |
| 빌드 | Gradle 단일 모듈, `build.gradle`(Groovy)로 작성한다 | 배포하는 앱이 하나다. [ADR](../adr/0010-java-and-boot-version.md) |
| 라이브러리 | Spring Boot가 버전을 관리하는 라이브러리는 `build.gradle`에 버전을 적지 않고, 나머지 라이브러리는 `7.9`처럼 정확히 적는다. 라이브러리를 새로 추가하는 절차는 [Spring 코드 작성](spring.md)의 '새로 도입할 때'를 따른다 | 버전이 자동으로 올라가 빌드가 깨지는 것을 막는다. [ADR](../adr/0010-java-and-boot-version.md) |
| DB와 테이블 | PostgreSQL 18 하나만 쓰고 Redis와 NoSQL은 쓰지 않는다. 테이블은 Flyway(SQL 파일을 순서대로 한 번씩 실행하는 도구)로 바꾼다. `ddl-auto`는 `validate`(Hibernate가 테이블을 바꾸지 않고 엔티티와 맞는지만 검사)다. `dev`와 `prod`에서는 앱이 아니라 [배포 과정](https://app.notion.com/p/445f4224351181ec8e1cfa149edea4fa)에서 Flyway의 SQL 파일을 실행한다 | 엔티티에 있는 테이블이나 컬럼이 DB에 없거나 타입이 다르면 서버가 시작되지 않는다. [Flyway](../adr/0011-flyway.md), [PostgreSQL](https://app.notion.com/p/PostgreSQL-445f4224351181398780e9b60d72780b), [Redis와 NoSQL](../adr/0044-postgresql-only.md) |
| 배포에서 실행하는 Flyway | `application.yml`에 있는 `validate-migration-naming`을 배포의 Flyway에도 똑같이 넘긴다. `out-of-order`와 `ignore-migration-patterns`는 넘기지 않고 Flyway의 기본값을 쓴다. SQL 파일의 위치는 `db/migration`이고 `dev`에만 샘플 데이터가 든 `db/sample`을 더한다 | 배포의 Flyway는 `application.yml`을 읽지 않는다. `validate-migration-naming`을 넘기지 않으면 이름을 잘못 지은 SQL 파일을 오류 없이 건너뛴다. 나머지 둘을 기본값으로 두면, SQL 파일의 순서가 틀렸거나 이미 적용한 SQL 파일이 저장소에서 지워졌을 때 배포가 멈춰 바로 안다. [ADR](../adr/0011-flyway.md) |
| SQL 파일의 순서 | `out-of-order`를 끄고, 항상 파일 이름의 시각 순서대로 실행한다. PR을 합치기 직전에 `develop`에 있는 가장 최신 SQL 파일과 내 SQL 파일의 이름을 비교한다. 내 파일의 시각이 더 이르면 가장 뒤가 되도록 내 파일의 이름을 바꾼다. 이름을 바꾼 파일을 로컬 DB에 이미 적용했으면 로컬 DB를 초기화한다 | 모든 DB에서 SQL이 같은 순서로 실행된다. [스키마 변경과 배포](https://app.notion.com/p/445f4224351181ec8e1cfa149edea4fa)와 같은 규칙이다. [ADR](../adr/0011-flyway.md) |
| `open-in-view` | 끈다 | 이 설정을 끄면 조회가 Service 안에서만 실행되고, 응답을 보내는 동안 DB 커넥션을 쓰지 않는다. [ADR](../adr/0034-n-plus-one.md) |
| 환경 | `local`, `test`, `dev`, `prod`로 나누고 서버에서는 `SPRING_PROFILES_ACTIVE`로 정한다. `application.yml`에는 운영 기준의 값을, 환경별 파일에는 운영과 다른 값만 적는다 | 서버에서 프로필을 빠뜨려도 운영 기준의 안전한 설정으로 실행된다. 내 PC에서는 프로필을 지정하지 않으면 `local`로 실행된다. [ADR](../adr/0043-config-properties.md) |
| 우리가 만든 설정값 | `loop.`으로 시작하는 이름을 붙이고 `@Validated @ConfigurationProperties` record로 받는다. 필드에는 `@NotBlank`나 `@NotNull`을 붙인다. 견본은 `KakaoProperties`다 | 값이 빠지면 서버가 시작되지 않아 값이 빠진 것을 배포할 때 바로 안다. [ADR](../adr/0043-config-properties.md) |
| 비밀값 | 환경변수로만 넣고 `.env.example`에는 환경변수의 이름만 적는다. 앱은 `.env` 파일을 직접 읽지 않으므로 환경변수는 IDE의 실행 설정이나 터미널에 넣는다. 환경변수를 추가하거나 바꾸면 PR 본문에 적는다. 키가 없어도 개발할 수 있으면 `application-local.yml`에 `${KAKAO_CLIENT_ID:none}`처럼 기본값을 적는다 | 저장소가 공개되어 있다. [설정과 비밀값 관리](https://app.notion.com/p/445f4224351181839405d2830a85165b) |
| Swagger | `prod`에서는 끈다 | `prod`에서 Swagger를 켜 두면 누구나 운영자용 API의 목록과 형식까지 볼 수 있다. [ADR](../adr/0049-swagger.md) |
| 운영자 지정 | 가입한 회원은 모두 `MEMBER`다. 운영자로 지정할 회원은 운영 DB에서 그 회원의 `role`을 `ADMIN`으로 바꾼다. `ADMIN`으로 바꾸면 그 회원이 웹에 다시 접속할 때부터, `MEMBER`로 되돌리면 바로 운영자 권한이 없어진다 | 운영자가 몇 명뿐이라, 운영자를 지정하는 화면은 만들지 않는다. [ADR](../adr/0013-access-by-url.md) |
