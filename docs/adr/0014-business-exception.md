---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181e1901ef2af50a39a3c
---

# 예외 클래스는 하나만 두고 오류 코드로 나눈다

## 배경

"없는 수업", "휴강한 수업"처럼 요청을 거절하는 상황을 코드에서 어떻게 표현할지 정해야 했다. 상황마다 예외 클래스를 만드는 방법, 예외 하나에 오류 코드를 담는 방법, 예외 없이 결과 객체로 돌려주는 방법이 있다.

판단 기준: 오류를 하나 추가할 때 고칠 파일 수, 웹이 받는 `code`를 한눈에 볼 수 있는지, 거절했을 때 저장하던 내용이 취소되는지

## 결정

`BusinessException` 하나만 두고, 도메인마다 enum으로 오류 코드를 만든다. `throw new BusinessException(LessonErrorCode.LESSON_NOT_FOUND)`처럼 던지면 `GlobalExceptionHandler`가 응답으로 바꾼다. 우리 코드에는 예외를 종류별로 잡아 다르게 처리하는 곳이 없고, 모두 "거절하고 이유를 알려 주는 것"으로 끝난다.

예외 클래스를 나누면 `catch`로 특정 상황만 처리할 수 있다. 그런 코드가 필요해지면 `getErrorCode()`로 상황을 구분하거나 그 상황의 예외 클래스만 추가한다.

오류 코드는 `LessonErrorCode`, `StudioErrorCode`처럼 도메인마다 나누고, 공통 코드가 똑같이 다룰 수 있게 모두 `ErrorCode` 인터페이스를 구현한다. 모든 도메인에서 쓰는 것(`CONFLICT` 등)만 `CommonErrorCode`에 둔다.

## 후보 비교

### 거절하는 상황을 나타내는 방법

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **예외 하나와 오류 코드 enum** (선택) | 오류를 추가할 때 enum에 한 줄만 적는다. 도메인의 오류와 HTTP 상태, 문구가 한 파일에 모인다 | `catch`에서 종류를 바로 구분할 수 없다 |
| 상황마다 예외 클래스. 예: `LessonNotFoundException` | 이름만 보고 상황을 안다. 필요한 것만 잡을 수 있다 | 오류마다 파일이 생기고, HTTP 상태와 연결하는 코드가 따로 필요하다 |
| 결과 객체로 반환. 예: `Result<Lesson, Error>` | 실패할 수 있다는 것이 메서드에 드러난다 | 호출하는 곳마다 결과를 확인해야 한다. 실패 결과를 확인만 하고 예외 없이 메서드가 끝나면 그 전에 저장한 내용이 취소되지 않는다 |
| checked 예외(`Exception` 상속) | 처리하지 않으면 컴파일이 실패한다 | 모든 메서드에 `throws`가 붙는다. Spring은 기본 설정에서 checked 예외가 나도 저장하던 내용을 취소하지 않는다 |

### 오류 코드를 두는 곳

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **도메인마다 enum 하나** (선택) | 도메인의 오류가 그 패키지에 있다. 세 명이 동시에 추가해도 충돌이 적다 | 다른 도메인의 오류 코드와 이름이 겹칠 수 있다. 겹치면 서버가 시작되지 않는다 |
| 전체를 enum 하나에 | 모든 오류를 한 파일에서 본다 | 기능을 만들 때마다 모두가 같은 파일을 고쳐 PR이 충돌한다 |

## 트레이드오프

- 오류 코드 enum이 HTTP 상태를 함께 가지므로 도메인 코드가 HTTP를 조금 알게 된다. 웹 API만 제공하는 서버라 오류 코드와 HTTP 상태를 따로 연결하는 표를 만들지 않는 쪽이 간단하다.

## 다시 볼 때

- 특정 오류만 잡아서 다르게 처리하는 코드가 여러 곳에 생길 때

## 참고

- [Spring: 예외와 롤백](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/rolling-back.html)
- [Spring: 오류 응답](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html)
