---
date: 2026-12-31
notion: https://app.notion.com/p/445f42243511811a85d8ebe77de0fc06
---

# 테스트와 자동 검사

기능을 만들거나 고칠 때 어떤 테스트를 작성하고, 코드가 바뀌었을 때 기존 테스트를 어떻게 다룰지 정한다. 테스트의 모양은 `WishApiTest`(API)와 `LessonTest`(엔티티)를 따른다. 외부 API와 `Job`(정해진 시간마다 실행되는 작업)의 테스트는 [외부 API와 후속 작업](external.md)을 따른다.

## 결정

### 무엇을 테스트할까

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 테스트의 종류 | API에 요청을 보내 응답과 DB를 확인하는 테스트를 기본으로 쓴다. 수업의 상태처럼 조건이 여러 갈래인 엔티티의 판단은 단위 테스트로 모든 경우를 확인한다. 커버리지(테스트가 실행한 코드의 비율) 기준은 두지 않는다 | 쿼리나 저장의 버그는 DB까지 가야 드러난다. [ADR](../adr/0036-api-test.md) |
| API마다 꼭 있어야 할 테스트 | 성공 1개, `@Operation`의 `description`에 적은 오류 코드마다 1개. 존재하지 않는 ID를 보냈을 때처럼 비슷한 오류들은 테스트 메서드 하나에서 함께 확인해도 된다. 회원의 데이터를 다루면 다른 회원의 데이터가 섞이지 않는지 보는 테스트 1개. 데이터를 바꾸는 API는 저장된 값까지 확인한다. 로컬에서만 켜는 API에는 이 테스트들을 요구하지 않는다 | 어떤 테스트가 빠졌는지 리뷰에서 바로 보인다. [ADR](../adr/0036-api-test.md) |
| 목록 API에 추가할 테스트 | 검색 조건마다 1개, 정렬 1개, 결과를 페이지로 나누는 API면 페이지 테스트 1개. 응답에 다른 테이블의 값이 포함되면 데이터가 1개일 때와 3개일 때 쿼리 수(`queriesOf`)가 같은지 확인한다 | 조건이 빠지거나 쿼리가 늘어나도 목록은 정상으로 보인다. [N+1](../adr/0034-n-plus-one.md) |
| 시각에 따라 달라지는 기능 | 결과가 바뀌기 바로 전과 바뀐 직후를 확인한다. 예: 시작 1초 전과 시작 시각 | 막 시작한 수업이 예정된 수업과 종료된 수업 양쪽에 모두 나오거나, 어느 쪽에도 나오지 않는 것을 막는다 |
| 한 번만 처리되어야 하는 기능 | 같은 요청을 동시에 보내는 테스트(`sendTogether`) 1개를 추가한다. 예: 여럿이 같은 수업을 수정하기 | 중복 처리 버그는 요청을 하나씩 보낼 때는 드러나지 않는다 |
| 작성하지 않는 테스트 | 값을 그대로 전달하는 코드, 로그인하지 않은 요청, 오류 응답의 형식 | 로그인하지 않은 요청과 오류 응답의 형식은 `CommonApiTest`가 모든 API를 한 번에 확인한다. [ADR](../adr/0036-api-test.md) |
| 시간이 부족할 때 | ① 다른 회원의 데이터가 보이거나 데이터가 잘못 저장·삭제되는 것 ② 응답과 오류 코드 ③ 목록의 조건과 정렬. 이 순서로 테스트를 작성하고, 작성하지 못한 테스트는 이슈로 남긴다 | 되돌리기 어려운 문제부터 막는다. [ADR](../adr/0036-api-test.md) |

### 어떻게 작성할까

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 이름 | `휴강한_수업을_찜하면_409를_준다`처럼 한글로 상황과 결과를 쓴다. 테스트 클래스 하나에서 API를 둘 이상 테스트하면 API마다 `@Nested class 찜하기`처럼 묶는다 | 실패한 목록만 보고 무엇이 깨졌는지 안다. [ADR](../adr/0037-korean-test-name.md) |
| 도구 | Spring Boot에 들어 있는 JUnit, AssertJ, `MockMvcTester`와 Testcontainers(테스트하는 동안 PostgreSQL을 Docker로 실행하는 도구)를 쓴다. Mockito는 아래의 가짜 객체에만 쓴다 | Spring Boot가 버전을 맞춰 주어 개발자가 직접 맞추지 않아도 된다. [ADR](../adr/0004-test-tools.md) |
| DB와 Spring 실행 | API와 `Job`의 테스트는 `IntegrationTest`를 상속한다. `IntegrationTest`가 PostgreSQL을 실행하고 테스트마다 테이블을 비운다. `@SpringBootTest`나 `@WebMvcTest`를 따로 붙이지 않고, `@Transactional`도 붙이지 않는다 | Spring을 한 번만 실행해 모든 테스트가 함께 쓴다. 테스트에 `@Transactional`을 붙이면 데이터가 저장되지 않는 버그가 있어도 테스트가 통과한다. [ADR](../adr/0003-real-postgresql-tests.md) |
| 가짜 객체(Mock) | 외부 API의 Client와 현재 시각만 가짜로 바꾼다. Client는 `IntegrationTest`에 `@MockitoBean`으로 선언해 함께 쓴다. `@Mock`, `@InjectMocks`로 Repository를 바꿔 Service만 테스트하지 않는다 | 가짜 Repository를 쓴 테스트는 쿼리가 틀려도 통과한다. [ADR](../adr/0036-api-test.md) |
| 테스트 데이터 | `support` 패키지의 Fixture(기본값을 채워 엔티티를 만드는 클래스)로 만들고 결과에 영향을 주는 값만 적는다. 예: `lesson(studio).canceled().create()`. 테스트의 현재 시각은 `NOW`로 고정되어 있으므로, 시각은 `NOW.plusDays(1)`이나 정해진 날짜로 적고 `LocalDateTime.now()`를 쓰지 않는다 | 엔티티에 필드가 늘어도 Fixture만 고치면 된다. 현재 시각이 고정되어 있어 테스트를 언제 실행해도 결과가 같다. [ADR](../adr/0004-test-tools.md) |
| 기대하는 응답 | API마다 성공 테스트 하나에서만 `data` 전체를 비교하고, 나머지 테스트는 확인하려는 값만 본다. 등록과 수정이 모든 값을 저장했는지는 조회 API의 `data` 전체로 확인해도 된다. 여러 API가 함께 쓰는 응답은 한 곳에서만 전체를 비교한다. 기대하는 값은 [노션의 API 명세](https://app.notion.com/p/API-445f42243511805885bcdd3c757d5d53)를 보고 JSON으로, 오류 `code`는 문자열로 적는다. 명세가 없으면 구현하기 전에 명세부터 작성한다. 서버의 응답을 복사하거나 우리 DTO와 enum으로 비교하지 않는다 | 응답의 필드 이름이 바뀌면 서버 개발자가 웹보다 먼저 안다. 우리 DTO로 비교하면 서버의 응답과 기대값이 함께 바뀌어 테스트가 통과한다. [ADR](../adr/0004-test-tools.md) |

### 실행하고 고칠 때

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| PR을 올리기 전 | `./gradlew check`로 포맷, 구조 검사, 테스트를 모두 실행한다. CI도 같은 명령을 실행한다. 검사에 걸리면 [자동 검사 도구](checks.md)를 따른다 | 사람, AI, CI의 기준이 같다 |
| 기존 테스트가 실패할 때 | 기획이나 API 명세가 바뀐 것이면 테스트를, 아니면 코드를 고친다. 쿼리 수나 외부 API에 보낸 요청을 확인하는 테스트도 마찬가지로 코드를 고친다 | 테스트를 코드에 맞춰 고치면 동작이 바뀐 것을 모르고 지나간다 |
| 버그를 고칠 때 | 버그가 재현되는 테스트를 먼저 작성한다 | 같은 버그가 다시 생기면 바로 안다 |
| 부하 테스트 | 공개하기 전에는 하지 않는다. 공개한 뒤 응답이 계속 느리거나 사용자가 크게 늘 것 같으면 [DB 성능 관리와 캐시](https://app.notion.com/p/DB-445f42243511818aa310d374cf53889b)에 따라 로컬에서 먼저 재현한다. 공개한 뒤에는 `dev` 서버에 부하를 보내지 않는다 | 초기에는 사용자와 데이터가 적을 것으로 예상한다. 공개한 뒤에 `dev`를 테스트하면 RDS를 함께 쓰는 `prod`도 느려질 수 있다. [ADR](../adr/0062-load-test.md) |
| 가끔 실패하는 테스트 | 다시 실행해 넘어가지 않는다. 바로 고칠 수 없으면 `@Disabled("#이슈 번호")`로 끄고 이슈를 남긴다 | 실패를 무시하면 실제 버그도 지나친다 |

## 예시

```java
class WishApiTest extends IntegrationTest {
    private Studio studio;
    private Member me;

    @BeforeEach
    void saveMembers() {
        studio = save(StudioFixture.studio(save(RegionFixture.region("마포구"))));
        me = save(MemberFixture.member(1L));
    }

    @Nested
    class 찜하기 {
        @Test
        void 휴강한_수업을_찜하면_409를_준다() {
            // given
            Lesson lesson = save(lesson(studio).canceled().create());

            // when
            MvcTestResult response = put(me, lesson.getId());

            // then
            assertError(response, 409, "LESSON_CANCELED");
            assertThat(countWishes(me)).isZero();
        }
    }
}
```

## 아직 정하지 않은 것

| 항목 | 정할 때 |
| --- | --- |
| 응답 시간 목표. API가 몇 초 안에 응답해야 빠르다고 볼지 정한다 | 공개한 뒤 로그에서 실제 응답 시간을 확인하고 |
