---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181138d7ec167d8a7210a
---

# Lombok은 네 가지만 쓴다

## 배경

Lombok은 getter와 생성자를 자동으로 만들어 주지만, 어노테이션에 따라 엔티티의 값을 어디서나 바꿀 수 있게 만들거나 의도하지 않은 조회를 일으킨다. AI가 작성한 코드에도 `@Data`와 `@Builder`가 자주 들어가므로 어디까지 허용할지 정해야 했다.

판단 기준: 직접 작성할 코드의 양, 잘못 쓰면 생기는 문제가 눈에 띄는지, 금지한 것을 자동으로 막을 수 있는지

## 결정

`@Getter`, `@RequiredArgsConstructor`, `@NoArgsConstructor(access = PROTECTED)`, `@Slf4j`만 쓴다. 나머지 Lombok 어노테이션은 `lombok.config`에서 막아, 사용하면 컴파일이 실패한다. `access = PROTECTED`를 빠뜨린 것은 막지 못하므로 리뷰에서 확인한다. Lombok을 쓰지 않으면 이런 규칙도 필요 없지만, 엔티티마다 getter를 직접 만들어야 해서 정작 읽어야 할 코드가 getter 사이에 묻힌다.

막은 어노테이션 가운데 자주 쓰이는 세 가지의 이유는 다음과 같다.

- **`@Data`, `@Setter`**: 엔티티의 값을 어디서나 바꿀 수 있어, 규칙을 검증하는 메서드를 거치지 않고 값이 바뀐다.
- **`@ToString`, `@EqualsAndHashCode`**: 연관된 엔티티의 값까지 읽으므로, 로그를 한 줄 남기기만 해도 조회가 실행되거나 오류가 난다. 엔티티를 `Set`에 넣은 뒤 DB에 저장하면 ID가 생겨, `Set`에서 같은 엔티티를 다시 찾지 못한다.
- **`@Builder`**: 필수값을 빠뜨려도 컴파일된다. 자세한 비교는 [엔티티는 create로 만들고 setter를 두지 않는다](0029-entity-create.md)에 있다.

## 후보 비교

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **네 가지만 허용** (선택) | 반복되는 코드는 없애고, 문제가 되는 어노테이션은 컴파일에서 막는다 | 새 어노테이션을 쓰려면 `lombok.config`를 고쳐야 한다 |
| 제한 없이 사용 | 코드가 가장 짧다 | 엔티티에 `@Data`를 붙이는 실수를 리뷰에서 찾아야 한다 |
| Lombok을 쓰지 않음 | 보이는 코드가 전부라 이해하기 쉽다. Java 버전을 올릴 때 Lombok의 지원을 기다리지 않는다 | getter와 생성자를 모두 작성하고 관리해야 한다 |

## 트레이드오프

- 짧은 코드를 얻는 대신 Java 버전을 올릴 때 Lombok이 지원하는지 먼저 확인해야 한다.
- DTO는 record로 만들므로 Lombok이 필요 없다. 엔티티, Spring이 만드는 클래스, enum에만 쓴다.

## 다시 볼 때

- 사용하려는 Java 버전을 Lombok이 지원하지 않을 때

## 참고

- [Lombok: `@Data`가 만드는 것](https://projectlombok.org/features/Data)
- [Lombok: 설정으로 사용을 막는 방법(`flagUsage`)](https://projectlombok.org/features/configuration)
