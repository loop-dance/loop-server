---
date: 2026-12-30
notion: https://app.notion.com/p/446f42243511819f981bf8eacd405a39
---

# 자동 검사 도구

`./gradlew check`가 무엇을 검사하는지, 코드가 걸렸을 때와 검사를 바꿀 때 어떻게 할지 정한다. 기능을 개발하는 동안에는 검사를 고칠 일이 거의 없다. `ArchitectureTest`, `TestCodeTest`, `SchemaTest`가 `develop`에 없으면 그 검사는 아직 실행되지 않으므로, 만들 때까지는 아래 표를 보고 직접 확인한다.

| 도구 | 막는 것 | 설정 |
| --- | --- | --- |
| Spotless | 서로 다른 들여쓰기와 줄바꿈. 로컬에서는 Spotless가 자동으로 고친다 | `build.gradle` |
| Error Prone | 컴파일은 되지만 잘못된 Java 코드. 예: `Set<Long>`에서 `Integer`를 찾는다, `catch`가 비어 있다 | `build.gradle` |
| NullAway | `@Nullable`인 값이 `null`인지 확인하지 않고 쓰는 코드. 예: 곡이 없을 수 있는 수업에서 `lesson.getSong().getId()`를 호출한다. 테스트 코드는 검사하지 않는다 | `build.gradle` |
| Lombok 설정 | 허용하지 않은 Lombok 어노테이션 | `lombok.config` |
| ArchUnit | 아래 표의 실수 | `ArchitectureTest`, `TestCodeTest` |
| 테스트 | 기능의 버그, 엔티티와 테이블 정의가 서로 어긋난 것(`SchemaTest`) | `src/test` |

ArchUnit(코드의 구조를 테스트로 검사하는 도구)은 어겨도 컴파일되고 실행되어 리뷰에서 놓치기 쉬운 것만 검사한다.

| 주제 | 검사하는 것 |
| --- | --- |
| 구조 | 클래스를 정해진 패키지에 두는지, Controller → Service → Repository 순서로 호출하는지, `global` 패키지의 코드가 도메인 코드를 참조하지 않는지, 다른 도메인의 Repository로 저장하거나 삭제하지 않는지 |
| 요청과 응답 | `@RequestBody`에 `@Valid`가 있는지, 요청 필드에 필수 여부와 길이를 적었는지, `memberId`를 URL로 받지 않는지, Controller가 DTO를 반환하는지 |
| 엔티티와 조회 | `BaseTimeEntity`를 상속하는지, 연관관계가 `LAZY`인 `@ManyToOne`뿐인지, 삭제 쿼리와 `@Modifying`을 정한 방법으로 썼는지, 목록 조회 쿼리가 결과를 정렬하는지 |
| 트랜잭션과 시각 | Service 클래스에 `@Transactional`이 있는지, 외부 API를 호출하는 클래스에는 `@Transactional`이 없는지, 시각의 타입은 `LocalDateTime`을 쓰고 현재 시각은 `now(clock)`으로 구하는지 |
| 테스트 코드 | `@Transactional`을 붙이지 않는지, 외부 API의 Client만 가짜로 바꾸는지, 응답을 우리 DTO로 읽지 않는지 |

## 결정

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 코드가 검사에 걸렸을 때 | 실패 메시지에 적힌 대로 코드를 고친다. 검사를 끄거나 기준을 낮추지 않는다 | 메시지에 문제와 고치는 방법이 함께 적혀 있다 |
| NullAway에 걸렸을 때 | 값이 정말 없을 수 있으면 `if (song == null)`로 확인하고, 값이 없을 때 할 일을 작성한다. DB 제약이나 앞의 코드 때문에 값이 항상 있으면 그 값을 `Objects.requireNonNull(…)`로 감싼다. `null`을 반환하거나 넘기는 것이 맞으면 그 반환값이나 파라미터에 `@Nullable`을 붙인다 | `requireNonNull`로 감싼 값이 `null`이면 서버가 500으로 응답한다. 오류만 없애려고 `requireNonNull`을 쓰면 문제가 그대로 남는다. [ADR](../adr/0063-nullaway.md) |
| 올바른 코드가 걸렸을 때 | ArchUnit에 걸렸으면 그 규칙에서 그 클래스 하나만 빼고 이유를 주석으로 적는다. Error Prone은 그 메서드에만 `@SuppressWarnings("검사 이름")`을 붙인다. `"all"`과 `@ArchIgnore`는 쓰지 않는다 | `"all"`은 모든 경고를, `@ArchIgnore`는 규칙 하나를 통째로 끄는데 빌드는 그대로 성공한다. [ADR](../adr/0038-archunit.md) |
| ArchUnit 규칙을 추가하는 조건 | 지켜야 할 내용이 표준에 적혀 있고, 어겨도 오류 없이 지나가며, 올바른 코드는 걸리지 않게 만들 수 있을 때만 추가한다. 이름과 코드 모양은 규칙으로 만들지 않는다 | 규칙이 많으면 관리할 코드가 늘고 올바른 코드도 막는다. [ADR](../adr/0038-archunit.md) |
| 같은 규칙에 예외가 또 필요할 때 | 두 번째 예외를 넣지 않고 규칙을 고치거나 지운다 | 예외가 계속 생기는 규칙은 실수를 막는 것보다 올바른 코드를 방해하는 일이 많다. [ADR](../adr/0038-archunit.md) |
| ArchUnit이 아닌 도구에 추가할 때 | Error Prone에 이미 있는 검사면 `build.gradle`에서 그 검사만 오류로 켠다. 실행 결과나 테이블을 확인해야 하는 검사면 테스트로 작성한다. 같은 것을 두 곳에서 검사하지 않는다 | 직접 만든 규칙보다 관리할 것이 적다. [ADR](../adr/0039-format-and-errorprone.md) |
| 규칙을 작성하는 방법 | 규칙의 이름은 지켜야 할 것을 한글로, `because`에는 어기면 생기는 문제와 고치는 방법을 적는다. ArchUnit에 이미 있는 검사(`layeredArchitecture`)로 할 수 있으면 그것을 쓴다. 규칙을 추가한 뒤에는 규칙을 일부러 어긴 코드를 만들어 검사가 실패하는지 확인한다 | 사람과 AI가 실패 메시지만 보고 코드를 바로 고칠 수 있다. 아무것도 막지 못하는 규칙이 남지 않는다. [ADR](../adr/0038-archunit.md) |
| 표준이 바뀌었을 때 | 표준, ArchUnit 규칙, 바뀐 규칙에 걸리는 코드를 같은 PR에서 고친다. AI가 검사를 바꾸거나 예외를 추가할 때는 먼저 사람에게 확인받는다 | 검사를 약하게 만드는 변경은 다른 검사에 걸리지 않는다 |

## 예시

```java
@ArchTest
static final ArchRule 엔티티는_BaseTimeEntity를_상속한다 =
        classes()
                .that()
                .areAnnotatedWith(Entity.class)
                .should()
                .beAssignableTo(BaseTimeEntity.class)
                .because("상속하지 않으면 고쳐도 updated_at이 그대로인데 오류가 나지 않는다. extends BaseTimeEntity를 붙인다");
```
