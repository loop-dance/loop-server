---
date: 2026-12-30
notion: https://app.notion.com/p/446f422435118177b603ee715a37ea5a
---

# 값이 없을 수 있으면 @Nullable로 표시한다

## 배경

곡이 정해지지 않은 수업처럼 값이 없을 수 있는 필드가 많다. 표시하지 않으면 `null`을 확인하지 않은 코드가 공개 뒤에 500을 내고, 웹도 어떤 필드가 비어 올 수 있는지 알 수 없다.

판단 기준: 코드만 보고 값이 없을 수 있는지 아는지, Swagger와 웹의 타입에도 표시되는지, 작성할 코드의 양

## 결정

값이 없을 수 있는 필드, 파라미터, 반환값에 `org.jspecify.annotations.Nullable`을 붙인다. 붙이지 않은 것은 항상 값이 있다는 뜻이다. Spring 7이 직접 사용하는 어노테이션이고, 응답 DTO에 붙이면 Swagger와 웹에서 생성한 타입에도 `null` 가능 여부가 표시된다. `@Nullable`은 여러 라이브러리에 있으므로 import할 때 패키지를 확인한다.

`Optional`은 Repository에서 하나를 찾을 때처럼 결과가 없을 수 있는 메서드의 반환값에만 쓴다. `orElseThrow`로 없을 때의 처리를 바로 이어 쓸 수 있기 때문이다.

## 후보 비교

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`@Nullable`로 표시** (선택) | 필드, 파라미터, 반환값에 모두 쓸 수 있다. Swagger에 반영된다. IDE가 확인하지 않은 코드를 알려 준다 | `null`인지 확인하지 않은 코드를 컴파일할 때 막으려면 [NullAway](0063-nullaway.md)를 함께 켜야 한다 |
| 모든 곳에 `Optional` | 값이 없는 경우를 처리하지 않으면 값을 꺼낼 수 없다 | `Optional`은 Java가 반환값용으로 만든 타입이다. 엔티티 필드에 쓰면 서버가 시작되지 않고, 요청과 응답에 쓰면 값을 매번 감싸고 풀어야 한다 |
| 표시하지 않음 | 작성할 것이 없다 | `null`일 수 있는지 매번 코드를 따라가며 확인한다. AI도 놓치기 쉽다 |

## 트레이드오프

- 코드가 간단한 대신, `@Nullable`을 붙이는 것만으로는 값을 확인하지 않은 코드를 막지 못한다. 이런 코드는 [NullAway](0063-nullaway.md)가 컴파일할 때 막는다.

## 다시 볼 때

- 공개한 뒤 `NullPointerException`으로 인한 500이 반복될 때

## 참고

- [Spring: Null-safety](https://docs.spring.io/spring-framework/reference/core/null-safety.html)
- [Java: `Optional`은 주로 반환 타입으로 쓴다](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Optional.html)
