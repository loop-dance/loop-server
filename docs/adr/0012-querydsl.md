---
date: 2026-12-30
notion: https://app.notion.com/p/445f4224351181a694aad83e030b0031
---

# 동적 조회 조건은 QueryDSL로 작성한다

## 배경

수업 목록은 날짜, 지역, 장르, 시간대, 난이도, 가격, 검색어 중 사용자가 선택한 조건만 적용해 조회해야 한다. 조건이 열 개가 넘어 조합마다 메서드를 만들 수 없으므로, 선택한 조건만 쿼리에 추가하는 방법(동적 쿼리)을 정해야 했다.

판단 기준: 조건을 추가하거나 제거할 때 수정할 곳의 수, 컬럼 이름을 잘못 썼을 때 발견되는 시점, 도구가 계속 유지보수되는지

## 결정

사용자가 선택하는 조건은 QueryDSL(조회 조건을 Java 코드로 작성하는 도구)로 작성하고, 조건이 고정된 조회는 Repository의 메서드 이름이나 `@Query`로 작성한다. QueryDSL을 쓰면 조건마다 짧은 메서드로 나눌 수 있고, 컬럼 이름을 잘못 쓰면 컴파일 단계에서 발견된다. Specification은 Spring Data JPA에 포함되어 있어 라이브러리를 추가할 필요가 없고, 설정을 더하면 필드 이름도 컴파일할 때 확인할 수 있다. 하지만 조건마다 코드가 길어지고, `가격 = 문자열`처럼 `equal`로 비교하는 값의 타입이 틀려도 컴파일된다.

라이브러리는 검색하면 먼저 나오는 `com.querydsl`이 아니라 `io.github.openfeign.querydsl`을 쓴다. 원래의 `com.querydsl` 프로젝트는 2024년 1월의 5.1.0이 마지막이고, 그 뒤에 공개된 보안 취약점(CVE-2024-49203)이 고쳐지지 않았다.

QueryDSL로 쓴 조회는 `LessonQueryRepository`처럼 별도의 클래스에 둔다.

## 후보 비교

### 선택한 조건만 적용하는 방법

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **QueryDSL** (선택) | SQL과 비슷한 순서로 읽힌다. 이름이나 타입이 틀리면 컴파일되지 않는다. 자주 쓰는 조건을 메서드로 분리해 재사용할 수 있다 | 라이브러리를 추가해야 한다. Spring Boot를 올릴 때 호환되는 버전을 따로 확인해야 한다 |
| Specification (Spring Data JPA의 기능) | 추가할 라이브러리가 없다. 조건을 조합할 수 있다. 새로 나온 `PredicateSpecification`으로 쓰면 예전보다 짧다 | `root.get("title")`처럼 이름을 문자열로 적으면 실행할 때에야 틀린 것을 안다. JPA 메타모델(`Lesson_` 클래스)을 만드는 도구를 추가하거나 `PropertyReference.of(Lesson::getTitle)`을 쓰면 컴파일할 때 안다. 그래도 `equal`에 넣는 값의 타입은 확인하지 않고, QueryDSL보다 코드가 길다 |
| `@Query`에 모든 조건 작성 (`:date is null or …`) | 새로 배울 것이 없다. 코드가 가장 짧다 | PostgreSQL에서는 조건마다 `cast`를 붙이지 않으면 실행할 때 오류가 난다. 고르지 않은 조건까지 쿼리 하나에 모두 들어간다. 잘못된 이름은 앱을 시작할 때 발견된다 |
| 네이티브 SQL | SQL을 그대로 쓰고 결과를 엔티티로 받을 수 있다 | 선택한 조건에 따라 SQL 문자열을 직접 조립해야 한다. 이름이 틀려도 컴파일된다 |
| jOOQ | SQL과 거의 같은 코드를 쓰고, 이름이 틀리면 컴파일되지 않는다. PostgreSQL에서는 무료다 | JPA와 다른 방식을 하나 더 익혀야 한다. 결과를 엔티티로 받지 않아 엔티티의 메서드를 쓸 수 없다 |

### 어떤 QueryDSL을 쓸까

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`io.github.openfeign.querydsl`** (선택) | 계속 새 버전이 나온다. CVE-2024-49203 취약점은 6.10.1에서 고쳤고 우리는 7.9를 쓴다 | 한 사람이 여가 시간에 관리한다 |
| `com.querydsl` | 예제와 자료가 가장 많다 | 2024년 1월 이후 새 버전이 없고, 요청의 정렬 조건으로 공격자가 쿼리를 바꿀 수 있는 취약점이 남아 있다 |

### QueryDSL 코드를 두는 곳

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **별도의 `LessonQueryRepository` 클래스** (선택) | 파일이 하나다. 이름만 보고 QueryDSL 조회인 것을 안다 | Service가 Repository를 두 개 주입받는다 |
| `LessonRepositoryCustom` 인터페이스와 `LessonRepositoryImpl` | Service가 `LessonRepository` 하나만 쓴다. 강의에서 많이 가르친다 | 조회 하나에 파일이 두 개 늘고, 이름이 `Impl`로 끝나지 않으면 연결되지 않는다 |
| Service에서 `JPAQueryFactory` 사용 | 파일이 늘지 않는다 | 조회와 업무 로직이 섞이고, 같은 조회를 다른 Service에서 쓸 수 없다 |

## 트레이드오프

- 코드가 짧고 안전해지는 대신, 한 사람이 관리하는 라이브러리에 의존한다. QueryDSL은 `repository` 패키지에서만 쓰므로, 관리가 중단되어도 그 파일들만 다른 방식으로 바꾸면 된다.
- `com.querydsl`의 예제는 코드가 거의 같아 그대로 참고할 수 있다. `com.querydsl` 라이브러리까지 함께 추가하면 같은 클래스가 두 벌이 된다.

## 다시 볼 때

- Spring Boot를 올리려는데 호환되는 QueryDSL 버전이 없을 때
- 보안 취약점이 발견됐는데 패치 버전이 나오지 않을 때

## 참고

- [CVE-2024-49203: 고쳐진 버전](https://github.com/advisories/GHSA-6q3q-6v5j-h6vg)
- [Spring Data JPA: 직접 만든 Repository 연결하기](https://docs.spring.io/spring-data/jpa/reference/repositories/custom-implementations.html)
- [OpenFeign QueryDSL](https://github.com/OpenFeign/querydsl): 프로젝트를 이어받은 배경과 관리 방식
- [Spring Data JPA: Specifications](https://docs.spring.io/spring-data/jpa/reference/jpa/specifications.html)
- [Spring Data: 메서드 참조로 필드 이름 적기](https://docs.spring.io/spring-data/commons/reference/4.2/property-paths.html)
- [jOOQ: 무료로 사용할 수 있는 범위](https://www.jooq.org/download/)
