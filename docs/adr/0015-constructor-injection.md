---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181e2bd84ef473804dc98
---

# 의존성은 생성자로 주입받는다

## 배경

Service가 Repository를 사용하려면 Spring에게 객체를 받아야 한다. 받는 방법은 필드에 `@Autowired`를 붙이는 것, 생성자로 받는 것, setter로 받는 것이 있고, 섞어 쓰면 클래스마다 모양이 달라진다.

판단 기준: 빠진 의존성을 언제 알 수 있는지, Spring 없이 객체를 만들 수 있는지, 작성할 코드의 양

## 결정

필드를 `private final`로 선언하고 Lombok의 `@RequiredArgsConstructor`로 생성자를 만든다. 생성자가 하나면 `@Autowired`도 필요 없다. 필드 주입은 코드가 한 줄 더 짧지만 `final`을 붙일 수 없고, `new`로 객체를 만들면 필드가 `null`인 채로 만들어진다.

## 후보 비교

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **생성자 주입** (선택) | 필요한 객체가 없으면 만들 수 없으므로 `null`인 채로 실행되지 않는다. `final`이라 나중에 바뀌지 않는다. Spring이 권장한다 | 의존성이 많아지면 생성자의 인자가 길어진다. `@RequiredArgsConstructor`를 쓰면 생성자를 직접 작성하지 않는다 |
| 필드 주입(`@Autowired`) | 가장 짧다. 강의와 예제에 많다 | `final`을 쓸 수 없다. Spring 없이 만든 객체는 메서드를 호출할 때 `NullPointerException`이 난다 |
| setter 주입 | 없어도 되는 의존성을 나중에 넣을 수 있다 | 의존성을 넣지 않아도 객체가 만들어져, 빠뜨린 것을 늦게 안다. 우리에게는 없어도 되는 의존성이 없다 |

## 트레이드오프

- 의존성이 처음부터 모두 필요한 대신, Service 두 개가 서로를 주입받으면 서버가 시작되지 않는다. 서로 주입받는 문제는 배포한 뒤보다 배포 전에 발견되는 편이 낫다.
- 테스트 클래스는 예외로 `@Autowired` 필드를 쓴다. 테스트 객체는 JUnit이 만들기 때문이다.

## 다시 볼 때

- Spring이 권장하는 방법이 바뀔 때

## 참고

- [Spring: 생성자 주입과 setter 주입](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html)
- [Spring: 생성자가 하나면 `@Autowired`를 생략한다](https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired.html)
- [Lombok은 네 가지만 쓴다](0018-lombok.md)
