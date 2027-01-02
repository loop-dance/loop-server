---
date: 2027-01-02
notion: https://app.notion.com/p/446f4224351181ee86dac630f595c474
---

# 쿠키의 JWT는 직접 만든 필터로 확인한다

## 배경

로그인 정보를 [JWT 쿠키로 주고받기로](0007-login-jwt-cookie.md) 했으므로, 요청마다 쿠키를 읽어 누구인지 확인하는 코드가 필요하다. Spring Security는 기본으로 `Authorization` 헤더의 토큰만 읽는다. 검색하면 나오는 예제는 대부분 `jjwt`(JWT 라이브러리)와 `UserDetailsService`(Spring Security가 회원을 조회할 때 쓰는 인터페이스)를 함께 쓰므로, 무엇을 쓰고 무엇을 뺄지도 정해야 했다.

판단 기준: 만료된 쿠키가 남아 있는 사람도 비회원 화면을 볼 수 있는지, 버전을 직접 맞춰야 하는 라이브러리가 늘어나는지, 요청마다 SQL이 추가되는지

## 결정

`LoginTokenFilter`가 요청마다 쿠키를 읽는다. 서명과 유효 기간이 맞으면 회원 ID를 `LoginMember`로 등록하고, Controller는 `@AuthenticationPrincipal LoginMember`로 받는다. 위조됐거나 만료된 쿠키는 로그인하지 않은 것으로 본다. 그래서 쿠키가 만료된 사람도 수업 목록은 그대로 보고, 찜처럼 회원만 쓰는 API에서만 401을 받는다.

JWT를 만들고 읽는 일은 Spring Security의 `spring-security-oauth2-jose`에 맡긴다. Spring Boot가 버전을 맞춰 준다.

`UserDetailsService`는 쓰지 않는다. 아이디로 회원을 찾아 비밀번호를 비교할 때 쓰는 인터페이스인데, 우리는 비밀번호가 없다. `UserDetailsService`를 만들지 않으면 Spring Boot가 기본 계정을 만들고 그 계정의 비밀번호를 로그에 출력하므로, `LoopApplication`에서 기본 계정을 만드는 자동 설정을 뺐다.

## 후보 비교

### 쿠키를 확인하는 코드

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **직접 만든 필터** (선택) | 만료된 쿠키를 비회원으로 처리한다. 코드가 40줄이 안 되어 전부 읽고 고칠 수 있다 | 로그인을 확인하는 코드를 우리가 관리한다 |
| Spring Security의 Resource Server(토큰 확인을 대신하는 기능) | 필터를 만들지 않는다. 토큰을 쿠키에서 읽는 코드만 추가한다 | 요청에 만료된 토큰이 있으면 비회원에게 연 API까지 401로 거절한다. 이 동작을 바꾸는 코드를 또 써야 한다 |
| 필터에서 `UserDetailsService`로 회원 조회 | 예제가 가장 많다. 탈퇴한 회원을 바로 거절한다 | 회원의 모든 요청에 SQL이 하나씩 늘어난다. 쓰지 않는 비밀번호 메서드까지 구현한다 |
| Interceptor | Spring Security를 몰라도 읽을 수 있다 | `SecurityConfig`의 권한 확인보다 늦게 실행되어 회원만 쓰는 URL이 모두 401이 된다 |

### JWT 라이브러리

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`spring-security-oauth2-jose`** (선택) | Spring Boot가 버전을 관리한다. 정해 둔 서명 방식이 아닌 토큰은 거절한다 | 한국어 예제가 `jjwt`보다 적다 |
| `jjwt` | 예제가 많고 코드가 짧다 | Spring Boot가 버전을 관리하지 않아 직접 적고 올려야 한다 |

## 트레이드오프

- 요청마다 DB를 조회하지 않는 대신 탈퇴한 회원의 쿠키도 만료될 때까지 필터를 통과한다. 로그인이 필요한 API는 조회만 할 때도 Service가 회원이 있는지 확인해 탈퇴한 회원이면 401로 거절하고(탈퇴 API만 200), 비회원도 쓰는 API에서는 비회원으로 본다. 조회 API에서 확인하지 않으면 다른 기기에 남은 쿠키로 접속한 사람이 비회원 화면 대신 오류 화면이나 빈 목록을 본다. 운영자 요청에서는 서버가 [DB에 저장된 역할을 한 번 더 확인한다](0013-access-by-url.md).
- 직접 만든 코드라 잘못 고치면 로그인이 뚫릴 수 있다. 위조, 만료, 용도가 다른 토큰을 거절하는지 `CommonApiTest`와 `AuthApiTest`가 확인한다.

## 다시 볼 때

- 다른 회사의 서버가 토큰을 가지고 우리 API를 호출하게 될 때. Resource Server를 다시 검토한다

## 참고

- [Spring Security: Resource Server가 토큰을 읽는 방법](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/bearer-tokens.html)
- [Spring Security: 필터의 순서](https://docs.spring.io/spring-security/reference/servlet/architecture.html)
- [jjwt](https://github.com/jwtk/jjwt)
