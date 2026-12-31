---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181f8ac0bd011e8b4eea3
---

# Service에 인터페이스를 만들지 않는다

## 배경

국내 예제에는 `LessonService` 인터페이스와 `LessonServiceImpl` 클래스를 나눠 만드는 코드가 많다. 우리도 모든 Service를 이렇게 나눌지 정해야 했다.

판단 기준: 구현을 실제로 바꿔 끼울 일이 있는지, 인터페이스가 없을 때 못 하는 일이 있는지, 관리할 파일 수

## 결정

Service는 클래스 하나로 만든다. 인터페이스는 구현이 두 개 이상 필요해졌을 때 만든다. 인터페이스를 두는 이유로 흔히 드는 세 가지가 우리에게는 해당하지 않는다.

- **트랜잭션**: Spring Boot는 인터페이스가 없는 클래스에도 `@Transactional`을 적용한다.
- **테스트에서 바꿔 끼우기**: 우리 테스트는 Service를 가짜 객체로 바꾸지 않고 실제 DB까지 실행한다. Mockito(가짜 객체를 만드는 테스트 도구)로도 인터페이스 없는 클래스의 가짜 객체를 만들 수 있다.
- **구현 교체**: `LessonService`의 구현이 두 개가 될 계획이 없다. 필요해지면 그때 IDE의 인터페이스 추출 기능으로 만들어도 호출하는 코드는 그대로다.

## 후보 비교

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **클래스만 만든다** (선택) | 메서드를 추가할 때 파일 하나만 고친다. IDE에서 호출하는 코드를 누르면 바로 구현으로 간다 | 구현이 두 개가 되면 그때 인터페이스를 만들어야 한다 |
| 모든 Service에 인터페이스와 `Impl`을 만든다 | 구현을 바꿔도 호출하는 코드가 그대로다. 예제에서 본 구조라 익숙하다 | 메서드를 추가할 때마다 두 파일을 고친다. 구현이 하나뿐이면 얻는 것이 없다 |

## 트레이드오프

- 파일이 절반으로 줄어드는 대신, 외부에 공개할 메서드만 골라 보여 주는 목록이 따로 없다. Service의 `public` 메서드가 그 역할을 한다.

## 다시 볼 때

- 같은 일을 하는 구현이 두 개 필요해질 때. 예: 알림을 카카오톡과 문자 가운데 골라 보낸다

## 참고

- [Spring: `@Transactional`은 인터페이스보다 클래스에 붙이는 것을 권장한다](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html)
- [Spring Boot: 기본으로 클래스 기반 프록시를 만든다](https://docs.spring.io/spring-boot/reference/features/aop.html)
