---
date: 2027-01-02
notion: https://app.notion.com/p/445f4224351181ebb635c6eb2323b5b6
---

# 엔티티와 조회

테이블과 엔티티를 만들고, 데이터를 조회·수정·삭제하는 코드를 작성할 때 적용한다. SQL 파일의 이름과 배포 순서, 컬럼을 바꾸거나 지우는 방법은 [스키마 변경과 배포](https://app.notion.com/p/445f4224351181ec8e1cfa149edea4fa)를 따른다.

## 결정

### 테이블과 엔티티

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 기본 모양 | 엔티티는 `BaseTimeEntity`를 상속하고, 기본 키는 `Long`과 `GenerationType.IDENTITY`를 쓴다. 테이블은 아래 예시의 모양을 따른다. 테이블이나 컬럼을 바꾸면 로컬과 개발 서버에 넣는 샘플 데이터(`R__sample.sql`)도 함께 고친다 | 상속하지 않으면 데이터를 고쳐도 `updated_at`이 바뀌지 않는다. [기본 키](../adr/0031-identity-key.md), [JPA](../adr/0032-jpa.md) |
| 여러 명이 쓰는 테이블 | 두 명 이상이 쓸 테이블은 SQL 파일과 엔티티만 담은 PR을 먼저 합친다. 기능은 그다음 PR로 올린다 | 같은 테이블을 각자 만들지 않는다 |
| 샘플 데이터 | `R__sample.sql`은 행의 ID를 고정하고 `on conflict (id) do update`로 넣는다. ID를 고정하기 어려운 중간 테이블의 행은 지우고 다시 넣는다 | 파일을 고칠 때마다 처음부터 다시 실행되므로, `insert`만 쓰면 두 번째 실행에서 키가 겹쳐 실패한다. [ADR](../adr/0011-flyway.md) |
| 제약 | 필수 여부, 길이, 유니크, 외래 키를 SQL에도 만든다. 가격이나 난이도처럼 범위가 있는 값과 URL에는 `check`도 붙이고, `check`로 막는 조건도 저장하기 전에 Java에서 확인해 오류 코드로 거절한다. 환불 규정처럼 긴 글은 `text`로 만들고 길이는 요청 DTO에서만 검증한다. 중복되면 안 되는 값은 저장하기 전에 Service에서도 확인한다 | 동시에 들어온 요청은 DB만 막을 수 있고, 무엇이 중복됐는지는 Service만 알려 줄 수 있다. `check`에만 맡기면 500으로 응답한다. [ADR](../adr/0058-db-constraints.md) |
| 인덱스 | 외래 키 컬럼과, 계속 늘어나는 목록의 기본 정렬(예: 수업의 `(starts_at, id)`)에 만든다. 그 밖의 인덱스는 느린 것이 확인된 뒤 [DB 성능 관리와 캐시](https://app.notion.com/p/DB-445f42243511818aa310d374cf53889b)에 따라 추가한다. 2,000자까지 받는 URL처럼 긴 값에 거는 유니크는 `md5(…)`로 만든다 | PostgreSQL은 외래 키에 인덱스를 만들어 주지 않고, 인덱스에 너무 긴 값을 넣으면 오류를 낸다. [ADR](../adr/0058-db-constraints.md) |
| 시각 | Java는 `LocalDateTime`, DB는 `timestamp`로 한국 시각을 저장한다. 현재 시각은 Service에서 `LocalDateTime.now(clock)`으로 한 번만 구해 엔티티와 조회 조건에 넘긴다. SQL 파일에서는 현재 시각을 `now() at time zone 'Asia/Seoul'`로 쓴다 | 타입이나 시간대를 섞으면 9시간 틀린 값이 오류 없이 저장된다. [ADR](../adr/0002-korean-time.md) |
| 정해진 종류 | enum으로 만들고 `@Enumerated(EnumType.STRING)`으로 저장한다. 장르처럼 운영자가 추가할 수 있는 종류는 테이블로 만든다 | 숫자로 저장하면 enum에 값을 추가했을 때 저장된 데이터의 뜻이 바뀐다. [ADR](../adr/0030-enum-string.md) |
| 연관관계 | 외래 키가 있는 쪽에 `@ManyToOne(fetch = FetchType.LAZY)`만 둔다. 다대다는 `LessonDancer`처럼 중간 엔티티를 만들고, 연결된 목록을 바꿀 때는 그 중간 엔티티를 모두 지우고 다시 저장한다 | 조회가 언제 실행되는지 코드에서 보인다. [ADR](../adr/0033-many-to-one.md) |
| 생성과 수정 | `Lesson.create(…)`로 만들고 `lesson.reschedule(startsAt, endsAt)`처럼 하는 일을 나타내는 메서드로 바꾼다. 함께 바뀌는 값은 한 메서드에서 받아 검증한다. 조회한 엔티티의 값을 바꾸면 자동으로 저장되므로 `save()`는 새로 만들 때만 호출한다 | `create`의 값을 하나라도 빠뜨리면 컴파일되지 않고, 조건에 맞지 않는 값이 저장되지 않는다. [ADR](../adr/0029-entity-create.md) |
| 시간이 지나면 바뀌는 상태 | 저장하지 않고, 엔티티의 메서드가 현재 시각을 받아 계산한다. 예: 종료, 휴강, 마감 같은 수업의 상태를 판단하는 `Lesson.statusAt(now)`. 같은 판단으로 목록을 거르는 조건은 `LessonConditions`처럼 클래스 하나에만 작성하고, 두 결과가 같은지 `LessonConditionsTest`로 확인한다 | 컬럼에 저장하면, 그 값을 바꾸기 전까지 이미 시작한 수업이 시작하지 않은 것으로 보인다. [ADR](../adr/0026-computed-status.md) |
| 바뀌기 전 값 | 바로 전 값만 필요하면 같은 테이블의 `previous…` 컬럼에 하나만 남긴다. 값이 있으면 바뀐 것으로 보므로, 바로 전 값으로 되돌리면 비운다. 변경 기록 테이블은 그 기록을 읽는 기능을 만들 때 추가한다 | 읽는 기능이 없는 기록을 저장하지 않는다. [ADR](../adr/0071-lesson-previous-values.md) |
| 경우에 따라 다른 곳에서 읽는 값 | 어디에서 읽을지는 엔티티의 메서드 한 곳에서 정한다. 예: 환불 규정은 학원이 연 수업이면 `studios`, 댄서가 연 수업이면 `lessons`에서 읽는다 | 화면마다 따로 판단하면 한 곳에서 다른 값이 나온다. [ADR](../adr/0072-lesson-host.md) |

### 조회

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 조회 방법 | 조건이 고정되어 있으면 메서드 이름이나 `@Query`로, 사용자의 선택에 따라 들어가거나 빠지는 조건이 있으면 QueryDSL(조회 조건을 Java 코드로 쓰는 도구)로 작성한다. 결과는 엔티티로 받고 응답 DTO는 Service에서 만든다. ID만 필요하면 ID 목록으로, 여러 대상의 개수를 한 번에 세면 `Map`으로 받는다 | 쿼리에서 DTO로 바로 받으면 상태처럼 계산하는 값을 쿼리에도 작성해야 한다. [ADR](../adr/0012-querydsl.md) |
| 연관된 데이터 | 연관된 데이터가 하나면 `@EntityGraph`나 `fetchJoin()`으로 함께 조회하고, 여러 개면 목록의 ID를 모아 연관 데이터를 한 번에 조회한다. 반복문 안에서 조회하지 않는다. 하나씩 따로 저장해야 하는 `Job`은 예외다. | 목록이 길어져도 쿼리 수가 늘지 않는다. [ADR](../adr/0034-n-plus-one.md) |
| 정렬 | 목록은 항상 정렬하고, 마지막 기준은 `id`처럼 그 목록 안에서 겹치지 않는 값으로 한다. 예: `findAllByStudioIdOrderByStartsAtAscIdAsc`. 운영자용 목록은 기획에 정한 순서가 없으면 최근에 등록한 순서(`id desc`)로 한다 | 정렬이 없거나 정렬 기준의 값이 같은 행이 있으면 PostgreSQL은 데이터를 고친 뒤 순서를 바꿔 돌려준다. [ADR](../adr/0046-offset-page.md) |
| 전체 개수 | 목록과 개수 쿼리가 같은 `matches(…)`를 쓴다. 다른 테이블의 값으로 거르는 조건은 `join` 대신 `in` 서브쿼리로 쓴다 | `join`하면 장르가 둘인 수업이 두 번 세어져 `수업 N개 보기`의 수가 실제 목록보다 커진다. [ADR](../adr/0046-offset-page.md) |
| 이름 검색 | 검색어를 띄어쓰기로 나눠 말마다 `SearchText.normalize`로 바꾸고, `search_text` 컬럼과 `LIKE`로 비교한다. `normalize`는 `search_text`를 만드는 식과 똑같이 공백과 작은따옴표(`'`, `‘`, `’`)를 지우고 소문자로 바꾼다. 말마다 찾을 이름 중 하나에 있으면 맞는 것으로 보고, 모든 말이 맞는 것만 찾는다. 말마다 맞은 이름이 달라도 된다. 어느 이름에서 찾을지는 기획 명세를 따른다. 화면에 나오지 않는 다른 표기는 `search_alias`에 적는다. 예: 화면의 이름이 `Tate McRae`면 `테이트 맥레이`를 적는다. `search_text`는 이름이 바뀌면 PostgreSQL이 다시 계산하므로 Java에서 채우지 않는다 | 대소문자와 띄어쓰기가 달라도 찾고, `에스파 위플래시`와 `위플래시 에스파`의 결과가 같다. [ADR](../adr/0035-search-like.md) |

### 동시 수정과 삭제

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 운영자가 수정하는 데이터 | 엔티티에 `@Version`을 두고, 조회 응답으로 준 `version`을 수정 요청에서 다시 받아 Service에서 지금 값과 비교한다. 다르면 `CONFLICT`(409)로 거절한다. | 나중에 저장한 사람이 먼저 저장한 내용을 지우지 않는다. `@Version`만 붙이고 `version`을 비교하지 않으면 정확히 동시에 저장한 요청의 충돌만 막는다. [ADR](../adr/0027-concurrency.md) |
| 켜고 끄는 기능 | 찜처럼 누를 때 행을 새로 저장하면, `findByIdForUpdate`로 회원의 행을 잠그고 이미 저장됐는지 확인한 뒤 저장한다. 이미 있는 행의 값만 바꾸는 기능은 회원의 행을 잠그지 않는다 | 버튼을 빠르게 두 번 눌러도 둘 다 성공으로 응답한다. [ADR](../adr/0027-concurrency.md) |
| 여러 기능이 서로 다른 값을 바꾸는 엔티티 | `Member`처럼 `@DynamicUpdate`를 붙여 바뀐 컬럼만 저장한다 | 로그인이 닉네임을 저장하면서, 그사이 다른 기능이 바꾼 값을 이전으로 되돌리는 것을 막는다. [ADR](../adr/0027-concurrency.md) |
| 삭제 | DB에서 행을 실제로 지운다. 삭제한 뒤에도 보여 줘야 하는 데이터만 행을 지우지 않고 `deleted_at`에 삭제한 시각을 저장한다. 어느 테이블이 그런지는 ERD를 따른다 | `deleted_at`을 두면 그 테이블을 조회할 때마다 삭제한 행을 빼야 한다. [ADR](../adr/0028-delete.md) |
| `deleted_at`이 있는 테이블을 조회할 때 | 삭제한 행은 결과에서 뺀다. 삭제한 뒤에도 보여 주기로 한 화면의 조회에서만 빼지 않는다. QueryDSL에서는 `LessonConditions.isNotDeleted`처럼 한 클래스에 모은 조건을 쓰고, Repository는 `JpaRepository` 대신 `Repository`를 상속해 필요한 메서드만 선언하고, 이름은 `findByIdAndDeletedAtIsNull`처럼 짓는다. 삭제한 행까지 찾거나 행을 실제로 지우는 메서드는 이름에서 용도가 보이게 따로 선언한다. 이미 있는 값인지, 사용 중인 데이터인지 확인할 때는 삭제한 행도 센다 | 삭제한 데이터가 화면에 나오지 않는다. 유니크 제약과 외래 키는 삭제한 행에도 적용되므로, 확인할 때 빼면 500이 된다. [ADR](../adr/0028-delete.md) |
| 다른 테이블이 외래 키로 가리키는 데이터를 지울 때 | 외래 키마다 `on delete cascade`를 붙일지 정한다. 가리키던 데이터와 함께 지워져도 되는 행이면 붙인다. 예: 회원을 지우면 그 회원의 찜도 함께 지운다. 남아야 하는 행이면 붙이지 않고, Service가 먼저 확인해 삭제 요청을 409로 거절한다. 예: 수업이 하나라도 있는 학원은 삭제하지 못한다. 실수로 지우면 안 되는 행에도 붙이지 않고, 지워야 할 때 Service가 먼저 지운다 | 필요한 데이터가 말없이 사라지지 않고, 회원을 가리키는 테이블을 추가해도 탈퇴 코드를 고치지 않는다. [ADR](../adr/0028-delete.md) |
| 여러 행을 한 번에 지울 때 | `deleteByMemberId`처럼 이름만으로 만들지 않고 `@Query`에 DELETE 문을 쓴다. 어노테이션은 `@Modifying(flushAutomatically = true)`로 붙인다 | 메서드 이름으로 만든 삭제는 행을 하나씩 지운다. 또 코드에서 뒤에 적은 `save`보다 DELETE가 늦게 실행되어, 새로 저장하는 행이 유니크 제약에 걸린다. [ADR](../adr/0028-delete.md) |
| 여러 행을 한 번에 고칠 때 | `@Query`에 UPDATE 문을 쓰고 `@Modifying(flushAutomatically = true)`를 붙이며, `updatedAt`도 직접 넣는다 | 쿼리로 고치면 `updated_at`이 자동으로 바뀌지 않는다. [ADR](../adr/0028-delete.md) |

## 예시

```sql
create table wishes (
  id bigint generated by default as identity primary key,
  member_id bigint not null,
  lesson_id bigint not null,
  created_at timestamp not null default (now() at time zone 'Asia/Seoul'),
  updated_at timestamp not null default (now() at time zone 'Asia/Seoul'),
  constraint uk_wishes_member_lesson unique (member_id, lesson_id),
  constraint fk_wishes_member foreign key (member_id) references members (id) on delete cascade,
  constraint fk_wishes_lesson foreign key (lesson_id) references lessons (id) -- 찜이 있는 수업을 실수로 지우지 못하게 cascade를 붙이지 않는다
);
create index idx_wishes_lesson_id on wishes (lesson_id); -- member_id는 유니크 제약의 첫 컬럼이라 이미 인덱스가 있다
```

```java
@Entity
@Table(name = "wishes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Wish extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    public static Wish create(Member member, Lesson lesson) {
        Wish wish = new Wish();
        wish.member = member;
        wish.lesson = lesson;
        return wish;
    }
}
```

사용자가 고른 조건만 적용하는 조회다. 목록과 개수가 같은 `matches(…)`를 쓴다. 사용자가 고르지 않은 조건의 메서드는 `null`을 반환하고, `where`가 `null`을 무시한다.

```java
// domain/lesson/repository/LessonQueryRepository.java
private static BooleanExpression[] matches(SearchLessonRequest request, List<Long> genreIds, LocalDateTime now) {
    return new BooleanExpression[] {
        LessonConditions.isUpcoming(lesson, now), // 삭제하지 않았고 아직 시작하지 않은 수업
        isInRegions(request.regionIds()),
        request.openOnly() ? LessonConditions.isOpen(lesson, now) : null,
        // 나머지 조건도 한 줄씩 추가한다
    };
}

/** 고른 지역 중 하나에만 맞아도 된다. */
private static @Nullable BooleanExpression isInRegions(List<Long> regionIds) {
    if (regionIds.isEmpty()) {
        return null;
    }
    return lesson.studio.id.in(
            JPAExpressions.select(studio.id)
                    .from(studio)
                    .where(studio.region.id.in(regionIds)));
}
```

## 아직 정하지 않은 것

| 항목 | 정할 때 |
| --- | --- |
| DB의 기본 시간대를 `Asia/Seoul`로 바꿀지. 앱 서버와 로컬 DB는 이미 한국 시각이고, 운영 DB에 직접 접속해 `now()`를 쓸 때만 달라진다 | DB 담당자가 개발·운영 DB를 만들 때 |
