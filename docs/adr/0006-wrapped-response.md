---
date: 2027-01-02
notion: https://app.notion.com/p/445f4224351181a59602c15e5ca977f8
---

# 응답은 status, code, message, data로 감싼다

## 배경

모든 API에서 공통으로 사용할 응답 형식을 정해야 했다. 나중에 바꾸면 서버와 웹의 모든 API 코드를 함께 수정해야 한다. [API 명세 규칙](https://app.notion.com/p/API-445f42243511805885bcdd3c757d5d53)은 공통 형식을 이 문서에서 정하라고 한다. 처음에는 성공 응답을 `{ status, data }`로 정했지만, 팀이 쓰는 API 명세 템플릿과 이 템플릿으로 쓴 첫 명세에는 `code`와 `message`도 있어 형식을 다시 정했다.

상태 코드를 `ResponseEntity`로 정할지, 공통 코드에 맡길지도 함께 정해야 했다.

판단 기준: 모든 응답의 형식이 일관적인지, 웹에서 API마다 작성해야 하는 코드, 같은 정보가 서로 다르게 표시될 가능성

## 결정

성공 응답은 `{ status, code, message, data }`로 감싸고, 오류 응답은 `{ status, code, message, errors }`로 반환한다. 둘 다 `status`로 시작하므로 본문만 봐도 결과를 알 수 있다. 성공 `code`는 `SUCCESS`, `message`는 `요청이 성공하였습니다.`로 통일한다. 상태 코드가 HTTP 응답과 본문 두 곳에 들어가지만, 공통 코드가 실제 HTTP 상태 코드를 읽어 본문에 넣으므로 두 값이 달라지지 않는다.

Controller는 `data`에 들어갈 record만 반환하고, 감싸는 일은 공통 코드(`DataResponseAdvice`)가 한다. 상태 코드가 200이 아니면 메서드에 `@ResponseStatus`를 붙인다. API마다 상태 코드가 하나로 정해져 있어 실행 중에 고를 일이 없으므로 `ResponseEntity`는 쓰지 않는다.

로그인처럼 쿠키나 헤더를 함께 보내는 API만 `ResponseEntity`로 반환하고, 본문에는 감싸지 않은 record를 넣는다. 돌려줄 데이터가 없으면 `ResponseEntity<Void>`로 반환한다. 이때도 공통 코드가 똑같이 감싼다. `HttpServletResponse`를 파라미터로 받으면 반환값이 없는 메서드의 응답을 Spring이 이미 끝난 것으로 보아, 공통 코드가 실행되지 않고 본문이 비어 나간다.

수업 하나를 조회했을 때의 차이는 다음과 같다.

```text
감싸기        200  { "status": 200, "code": "SUCCESS", "message": "요청이 성공하였습니다.", "data": { "id": 1, "price": 30000 } }
감싸지 않기   200  { "id": 1, "price": 30000 }
```

오류 응답은 `GlobalExceptionHandler` 한 곳에서 만든다. 로그인 확인처럼 Controller보다 먼저 실행되는 필터에서 난 오류도 `HandlerExceptionResolver`로 넘겨 같은 곳에서 처리한다.

수정·삭제·상태 변경도 200과 공통 성공 본문으로 응답하고, 돌려줄 데이터가 없으면 `data`는 `null`이다. 등록은 201을 유지한다. 204 응답은 HTTP 규격상 본문을 가질 수 없어 공통 형식을 담지 못하므로 사용하지 않는다.

## 후보 비교

### 응답의 형식

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`{ status, code, message, data }`로 감싸기** (선택) | 성공 응답이 모두 같은 형식이라 공통 값을 추가하기 쉽다. API 명세 템플릿과 같다 | 웹에서 항상 `data`를 한 번 더 꺼내야 한다. Swagger로 생성한 타입도 한 단계 깊어진다. 성공 `code`와 `message`는 값이 항상 같아 웹이 쓸 일이 없다 |
| `{ status, data }`로 감싸기 | 값이 항상 같은 필드를 보내지 않는다 | API 명세 템플릿과 달라 명세를 쓸 때마다 고쳐야 한다 |
| 감싸지 않기 | 웹에서 응답을 바로 사용할 수 있다. 상태 코드가 HTTP 응답 한 곳에만 있다 | 본문만 봐서는 성공인지 오류인지 필드로 짐작해야 한다. 공통 값을 추가하려면 헤더를 사용해야 한다 |
| 오류만 표준 형식(ProblemDetail)으로 반환 | 공식 표준(RFC 9457)이고 Spring이 기본으로 지원한다 | 사용하지 않는 `title`이 포함된다. 웹에 필요한 `code`와 `errors`는 직접 추가해야 한다 |
| 항상 200으로 응답하고 본문의 `code`로만 구분 | 웹이 본문만 보면 된다 | 브라우저, CloudWatch(AWS의 모니터링 도구), UptimeRobot(서버가 살아 있는지 확인하는 도구)이 실패를 성공으로 센다 |

### Controller에서 응답을 만드는 방법

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **record만 반환하고 공통 코드가 감싼다** (선택) | 모든 Controller가 짧고 똑같다. 감싸는 것을 빠뜨릴 수 없다 | Controller만 봐서는 감싸진다는 것을 알 수 없다 |
| `ResponseEntity<DataResponse<T>>`를 반환 | 상태 코드와 헤더를 코드에서 바로 정한다 | API마다 같은 코드를 반복한다. 빠뜨리면 그 API만 형식이 다르다 |
| 쿠키를 보내는 API에서 `HttpServletResponse`를 파라미터로 받는다(이전 결정) | 다른 API처럼 record만 반환한다 | 로그아웃처럼 반환값이 없으면 본문이 비어, 성공했는데도 웹이 JSON을 읽다가 실패한다 |

### 오류 응답을 만드는 곳

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`ResponseEntityExceptionHandler`를 상속한 클래스 하나** (선택) | 깨진 JSON, 없는 URL처럼 Spring이 던지는 오류의 상태 코드를 부모가 이미 정해 두었다. 우리는 본문의 형식만 바꾼다 | 부모의 메서드를 알아야 고칠 수 있다 |
| `@ExceptionHandler`를 예외마다 작성 | 상속 없이 읽을 수 있다 | Spring이 던지는 예외를 하나라도 빠뜨리면 400이 500으로 나간다 |
| 필터의 오류는 필터에서 JSON을 직접 작성 | 필터만 보면 된다 | 오류 형식을 만드는 곳이 둘이 되어 한쪽만 고치게 된다 |

## 트레이드오프

- 응답 형식이 일관되는 대신 웹에서 `data`를 꺼내야 한다. 웹의 공통 요청 함수에서 한 번만 처리하면 화면 코드에서는 신경 쓰지 않아도 된다.
- Controller가 짧아지는 대신 감싼 결과는 코드에 보이지 않는다. Swagger에는 감싼 형식으로 표시된다.
- 우리 서비스에 필요한 값만 담는 대신, 널리 쓰이는 표준 오류 형식을 따르지 않는다. 오류 형식은 [API 응답 형식](../standards/api.md)에 정리한다.

## 다시 볼 때

- 외부 회사나 외부 개발자에게 API를 제공하게 될 때

## 참고

- [RFC 9457: 표준 오류 형식](https://www.rfc-editor.org/rfc/rfc9457)
- [Spring: 오류 응답](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html)
- [RFC 9110: 204 응답은 본문이 없다](https://www.rfc-editor.org/rfc/rfc9110#name-204-no-content)
