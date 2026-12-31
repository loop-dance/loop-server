---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181919135c991fdff3473
---

# 이름은 값의 종류가 보이게 짓는다

## 배경

휴강 여부를 `isCanceled`로 쓰는 사람과 `canceled`로 쓰는 사람이 있고, 시작 시각은 `startTime`, `startAt`, `startsAt`이 모두 자연스럽다. 이런 이름은 DB 컬럼과 API 응답에도 그대로 나가므로, 섞이면 웹도 필드마다 이름을 확인해야 한다.

판단 기준: 이름만 보고 값의 종류를 아는지, 필드·컬럼·JSON에서 같은 이름을 쓸 수 있는지, 정하기 쉬운지

## 결정

boolean 값에는 `is`를 붙이지 않고, 시각은 `At`, 날짜는 `Date`로 끝낸다. 어느 쪽을 골라도 코드는 동작하므로, 필드·컬럼·JSON에서 글자를 바꾸지 않고 그대로 쓸 수 있는 형태를 골랐다. `is`는 `lesson.isSubstituted(now)`처럼 계산해서 답하는 메서드에만 남겨, 저장된 값과 구분한다.

`is`를 붙이면 boolean이라는 것이 더 분명하다. 하지만 엔티티의 필드가 `isCanceled`여도 Lombok이 만드는 getter는 `isCanceled()`로, 필드 이름이 `canceled`일 때의 getter와 같아서, 필드 이름과 메서드 이름의 관계가 필드마다 달라 보인다.

## 후보 비교

### boolean 값

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`canceled`** (선택) | 컬럼 `canceled`, JSON `"canceled"`와 이름이 같다 | 형용사로 짓기 어려운 값은 이름을 고민해야 한다 |
| `isCanceled` | boolean이라는 것이 바로 보인다 | 컬럼이 `is_canceled`가 된다. 저장된 값을 읽는 getter와 값을 계산해 판단하는 메서드가 둘 다 `is`로 시작해 구분되지 않는다 |
| `canceledYn` | 국내 업무 시스템에서 흔하다 | `Y`와 `N`을 비교하는 코드가 필요하다 |

### 시각과 날짜

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`startsAt`, `startDate`** (선택) | 시각과 날짜가 이름으로 구분된다. `created_at`처럼 널리 쓰는 형식과 맞는다 | `starts`의 `s`를 빠뜨리기 쉽다 |
| `startTime`, `startDate` | 처음 보는 사람도 읽기 쉽다 | `startTime`이 날짜까지 포함하는지, 19시 30분만 뜻하는지 알 수 없다 |
| `startDateTime` | 뜻이 가장 정확하다 | 이름이 길고 `createdAt`과 형식이 다르다 |

## 트레이드오프

- 이름이 통일되는 대신 처음에는 네이밍 규칙의 표를 찾아봐야 한다. 기존 엔티티의 필드를 보고 따라 쓰면 대부분 맞는다.

## 다시 볼 때

- 웹 팀이 다른 형식으로 응답을 받기로 합의할 때

## 참고

- [Lombok: `@Getter`가 boolean 필드의 이름을 만드는 방법](https://projectlombok.org/features/GetterSetter)
