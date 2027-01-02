---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181cdb470ddfa176d4d24
---

# 연관관계는 @ManyToOne 단방향만 쓴다

## 배경

JPA에서는 수업에서 댄서로, 댄서에서 수업으로 양쪽에 연관관계를 둘 수 있고 `@ManyToMany`로 중간 테이블을 숨길 수도 있다. 자유롭게 쓰면 엔티티마다 모양이 달라지고, 조회가 언제 실행되는지 예상하기 어려워진다.

판단 기준: 코드만 보고 실행될 SQL을 예상할 수 있는지, 관계에 값을 추가할 수 있는지, 양쪽을 맞춰야 하는 코드가 생기는지

## 결정

외래 키를 가진 쪽에만 `@ManyToOne(fetch = FetchType.LAZY)`를 둔다. 여러 개로 이어지는 관계는 `LessonDancer`처럼 중간 엔티티를 만들고 Repository로 조회한다. 테이블의 외래 키와 엔티티의 필드가 일대일로 맞아서, 테이블만 알면 엔티티를 예상할 수 있다.

양방향이면 `lesson.getDancers()`로 바로 꺼낼 수 있어 편하다. 하지만 이 한 줄이 조회를 실행한다는 것이 코드에 보이지 않아 반복문에서 N+1이 생긴다.

## 후보 비교

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`@ManyToOne` 단방향과 중간 엔티티** (선택) | 조회가 언제 실행되는지 Repository 호출로 보인다. 중간 엔티티에 순서 같은 값을 추가할 수 있다 | 여러 개를 가져올 때 조회 메서드를 하나 더 작성한다 |
| 양방향(`@OneToMany` 추가) | 부모에서 자식 목록을 바로 꺼낸다 | 양쪽 값을 함께 맞춰야 한다. `@ToString`이나 JSON으로 바꿀 때 서로를 계속 따라가다 오류가 난다 |
| 부모에만 `@OneToMany` | 부모만 저장하면 자식도 저장된다 | 중간 테이블이 생기고, 자식 하나만 추가해도 JPA가 중간 테이블의 행을 모두 지우고 다시 넣는다. 자식 5개에 하나를 추가하는 데 SQL이 10번 실행됐다. `@JoinColumn`을 붙이면 지우지는 않지만 외래 키를 넣는 UPDATE가 한 번 더 실행된다 |
| `@ManyToMany` | 중간 엔티티 없이 목록으로 다룬다 | 중간 테이블에 순서나 등록 시각을 추가할 수 없다. `List`로 만들면 하나를 추가해도 JPA가 중간 테이블의 행을 모두 지우고 다시 넣는다 |
| 연관관계 없이 ID만 저장 | 엔티티가 서로를 모른다 | 함께 조회할 때마다 조인 조건을 직접 쓴다 |

## 트레이드오프

- SQL을 예상하기 쉬운 대신 화면에 필요한 목록을 직접 조회해 합쳐야 한다. 합치는 코드는 `LessonSummaryService`처럼 Service 하나에 모은다.
- 수정 화면은 댄서 목록 전체를 보내므로, 서버는 그 수업의 중간 엔티티를 SQL 한 번으로 모두 지우고 받은 목록을 다시 저장한다. 바뀐 것만 골라 저장하면 SQL은 줄지만 비교하는 코드가 필요하다.
- `@ManyToOne`은 `fetch`를 적지 않으면 연관된 엔티티를 항상 함께 조회한다. `fetch = FetchType.LAZY`는 빠뜨리기 쉬워 구조 검사(ArchUnit)로 확인한다.

## 다시 볼 때

- 부모와 자식을 항상 함께 읽고 저장하는 데이터가 생길 때. 예: 주문과 주문 항목

## 참고

- [제약은 DB에도 만든다](0058-db-constraints.md)
- [Jakarta Persistence 3.2: `@ManyToOne`의 기본값은 EAGER다](https://jakarta.ee/specifications/persistence/3.2/jakarta-persistence-spec-3.2)
- [Hibernate User Guide: 연관관계](https://docs.hibernate.org/orm/7.4/userguide/html_single/)
