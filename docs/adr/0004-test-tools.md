---
date: 2026-12-30
notion: https://app.notion.com/p/445f4224351181eb93fec199696ecde8
---

# 테스트 도구는 Spring Boot 기본 도구를 사용한다

## 배경

API 테스트에서 요청을 보내는 도구, 테스트 데이터를 만드는 방법, 응답의 필드 이름과 구조가 웹과 약속한 대로인지 검증하는 방법을 정해야 했다. 테스트가 많아진 뒤 도구를 바꾸면 모든 테스트를 수정해야 한다. 공개까지 시간이 많지 않아 테스트 때문에 일정이 늦어지지 않아야 한다.

판단 기준: 새로 배우거나 버전을 맞춰야 하는 도구의 수, 테스트가 실패했을 때 원인을 바로 알 수 있는지, 잡을 수 있는 버그의 범위

## 결정

요청은 Spring Boot에 포함된 `MockMvcTester`로 보내고 AssertJ로 검증한다. 테스트 데이터는 직접 만든 Fixture(기본값을 채워 엔티티를 생성하는 클래스)로 만든다. 웹과 약속한 응답 형식은 API마다 응답 전체를 기대값과 한 번 비교해 검증한다. 응답 형식 검증 전용 도구(Pact, Spring REST Docs)를 쓰면 기능이 더 많지만, 서버와 웹이 하나씩뿐인 지금은 설정하고 배우는 비용이 더 크다.

## 후보 비교

### 요청 도구

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **MockMvcTester** (선택) | Spring Boot에 포함되어 있다. 서버를 실행하지 않아 빠르고, 실패하면 요청과 응답 내용을 함께 출력한다 | 실제 Tomcat(요청을 받는 웹 서버)을 거치지 않으므로, URL에 허용되지 않는 문자가 있는 경우처럼 Tomcat이 먼저 거절하는 요청은 테스트할 수 없다 |
| 서버를 실행하고 RestTestClient 사용 | Spring Boot에 포함되어 있다. 실제 사용자의 요청과 같은 경로로 검증한다 | 서버를 실행하는 만큼 느리고, 우리 코드의 버그를 추가로 잡아내는 경우는 거의 없다 |
| RestAssured | 문장처럼 읽히는 문법이다. 예제가 많다 | Spring Boot가 버전을 관리하지 않아, Spring Boot를 올릴 때마다 호환 여부를 확인해야 한다 |

### 테스트 데이터

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **직접 만든 Fixture** (선택) | 엔티티의 `create()`를 거치므로 유효하지 않은 데이터를 만들 수 없다. 어떤 값을 쓰는지 코드에서 확인할 수 있다 | 엔티티마다 클래스를 하나씩 만들어야 한다 |
| Fixture Monkey, Instancio (값을 자동으로 채우는 도구) | 필드가 많아도 한 줄로 생성할 수 있다 | 값을 고정하지 않으면 실행할 때마다 달라져 테스트가 가끔 실패할 수 있다. 별도로 설정하지 않으면 `create()`를 거치지 않아 유효하지 않은 데이터가 만들어진다 |

### 웹과 약속한 응답 형식 검증

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **응답 전체를 한 번 비교** (선택) | 추가 도구가 필요 없다. 필드 이름이 바뀌거나 필드가 누락되면 테스트가 바로 실패한다 | 웹이 실제로 사용하는 필드인지는 알 수 없다 |
| Pact (웹이 사용하는 필드를 웹에서 정의) | 서버는 웹이 실제로 사용하는 필드만 지키면 된다 | 웹 팀도 함께 도입해야 한다. 웹이 정의한 내용을 서버에 공유할 방법도 필요한데, 공식 문서는 전용 서버(Pact Broker)를 권장한다 |
| Spring REST Docs | 테스트로 API 문서까지 만들 수 있다 | 응답 필드마다 설명을 작성해야 하고, 빠뜨리면 테스트가 실패한다. API 명세는 이미 노션과 Swagger에 있다 |

## 트레이드오프

- 빠르게 시작하는 대신 Tomcat이 거절하는 요청은 테스트로 검증하지 못한다. 이런 요청은 로컬에서 서버를 실행해 로그로 확인한다.
- 응답 전체를 비교하므로 필드를 추가할 때마다 테스트의 기대값을 수정해야 한다. 여러 API가 공유하는 응답은 한 테스트에서만 전체를 비교해 수정할 곳을 하나로 줄인다.

## 다시 볼 때

- 웹 외에 다른 앱이나 외부 회사도 우리 API를 사용하게 될 때
- 엔티티의 필드가 많아져 Fixture 수정에 기능 개발보다 많은 시간이 들 때

## 참고

- [Spring: MockMvcTester](https://docs.spring.io/spring-framework/reference/testing/mockmvc/assertj.html)
- [Spring: MockMvc로 검증할 수 없는 것](https://docs.spring.io/spring-framework/reference/testing/mockmvc/vs-end-to-end-integration-tests.html)
- [Spring: RestTestClient](https://docs.spring.io/spring-framework/reference/testing/resttestclient.html)
- [토스: 가치있는 테스트를 위한 전략과 구현](https://toss.tech/article/test-strategy-server)
- [Fixture Monkey](https://naver.github.io/fixture-monkey/), [Instancio](https://www.instancio.org/user-guide/)
- [Pact: 계약을 공유하는 방법](https://docs.pact.io/getting_started/sharing_pacts), [Spring REST Docs](https://docs.spring.io/spring-restdocs/docs/current/reference/htmlsingle/)
