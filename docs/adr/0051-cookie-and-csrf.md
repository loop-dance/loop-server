---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181f5b81bc10d2862ac9e
---

# 로그인 정보는 HttpOnly 쿠키로 주고받는다

## 배경

로그인한 뒤의 요청마다 웹이 로그인 정보를 함께 보내야 한다. 브라우저가 자동으로 보내는 쿠키를 쓸지, 웹 코드가 로그인 정보를 저장했다가 헤더에 넣어 보낼지에 따라 웹 개발자가 할 일과 막아야 할 공격이 달라진다. 쿠키를 쓰면 다른 사이트가 사용자 모르게 우리 서버에 요청을 보내는 공격(CSRF)을 어떻게 막을지도 정해야 한다.

판단 기준: 웹에 악성 스크립트가 들어왔을 때 로그인 정보를 가져갈 수 있는지, 다른 사이트가 보낸 요청이 거절되는지, 웹에서 작성할 코드의 양

## 결정

`HttpOnly`, `Secure`, `SameSite=Lax`를 붙인 쿠키로 주고받는다. `HttpOnly`가 있으면 웹의 JavaScript가 쿠키를 읽을 수 없어, 악성 스크립트가 들어와도 로그인 정보 자체를 가져가지는 못한다. 웹은 요청에 `credentials: "include"`만 붙이면 된다.

Spring Security의 CSRF 토큰(우리 웹에서 온 요청인지 확인하려고 함께 보내는 값)은 쓰지 않는다. OWASP(웹 보안 지침을 만드는 단체)는 `SameSite` 하나만 믿지 말고 다른 방법과 함께 쓰라고 권하므로, 아래 두 가지로 CSRF를 막는다.

- `SameSite=Lax`이면 다른 사이트에서 보낸 등록·수정·삭제 요청에 쿠키가 붙지 않는다.
- 같은 도메인 아래의 다른 주소(`other.loop.com`)에서 보낸 요청에는 쿠키가 붙는다. 이 요청은 서버의 CORS 검사(허용한 웹 주소에서 온 요청인지 확인하는 검사)가 `WEB_ORIGINS`에 없는 주소인 것을 보고 403으로 거절한다.

브라우저에서, 다른 사이트와 같은 도메인의 다른 주소 두 경우 모두 로그아웃, 찜하기, 탈퇴 요청을 보내 모두 실패하는 것을 확인했다. 다른 사이트의 링크를 누르기만 해도 조회(GET) 요청이 쿠키와 함께 실행되므로, 위의 두 방법은 GET 요청을 막지 못한다. 그래서 지킬 것이 세 가지 있다.

- GET API에서 데이터를 바꾸지 않는다
- `SameSite`를 `None`으로 바꾸지 않는다
- `WEB_ORIGINS`에는 우리 웹의 주소만 정확히 적는다. `*.loop.com`처럼 넓게 적지 않는다

## 후보 비교

### 로그인 정보를 어디에 둘까

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`HttpOnly` 쿠키** (선택) | JavaScript가 읽을 수 없다. 저장과 전송을 브라우저가 한다 | 웹과 서버가 같은 도메인 아래에 있어야 한다. CSRF를 막는 설정이 필요하다 |
| `localStorage`에 두고 `Authorization` 헤더로 전송 | 도메인이 달라도 된다. 자동으로 전송되지 않아 CSRF가 생기지 않는다 | 악성 스크립트가 토큰을 읽어 다른 곳에서 쓸 수 있다. 모든 요청에 헤더를 넣는 코드가 필요하다 |
| 웹의 메모리에만 둔다 | 저장된 것이 없어 훔치기 어렵다 | 새로고침하면 토큰이 사라져, 토큰을 다시 받아 올 때 쓸 쿠키가 결국 필요하다 |

### 다른 사이트가 보낸 요청을 어떻게 막을까

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`SameSite=Lax`와 CORS** (선택) | CSRF를 막으려고 웹과 서버에 작성할 코드가 없다 | GET API에서 데이터를 바꾸거나 `WEB_ORIGINS`를 넓게 적으면 CSRF를 막지 못한다 |
| CSRF 토큰 | CORS 설정을 잘못해도 CSRF를 막는다. Spring Security가 권장하는 방법이다 | 웹이 토큰을 받아 두었다가 요청마다 헤더에 넣어야 한다. 웹이 토큰을 빠뜨리면 서버가 403으로 거절한다 |
| `SameSite=Strict` | 다른 사이트의 링크로 들어온 첫 요청에도 쿠키가 붙지 않는다 | 우리 API는 웹 페이지가 열린 뒤에 웹이 호출하므로, `Strict`가 `Lax`보다 더 막아 주는 요청이 거의 없다 |

## 트레이드오프

- 웹이 할 일이 적은 대신 웹과 서버의 주소가 `loop.com`과 `api.loop.com`처럼 같은 도메인 아래에 있어야 한다. 로컬의 `localhost`에서 개발 서버를 호출할 때는 웹 개발 서버의 프록시를 거친다.
- CSRF를 막는 코드를 작성하지 않는 대신 GET API, `SameSite`, `WEB_ORIGINS`에 관한 위의 세 가지를 지켜야 한다. 이 세 가지를 어기는 변경은 자동으로 검사하지 않으므로 리뷰에서 확인한다.
- 우리 도메인 아래의 다른 사이트가 우리 쿠키를 다른 값으로 덮어쓰는 것은 막지 못한다. 쿠키 이름 앞에 `__Host-`를 붙이면 막을 수 있지만, https에서만 저장되어 로컬에서는 다른 이름을 써야 한다. 지금은 우리 도메인 아래에 다른 사람의 사이트가 없어 `__Host-`를 붙이지 않는다.

## 다시 볼 때

- 웹과 서버의 도메인이 달라지거나 모바일 앱을 만들게 될 때
- 우리 도메인 아래에 외부 서비스나 다른 사람이 내용을 올리는 사이트를 연결하게 될 때

## 참고

- [MDN: `Origin` 헤더](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Origin)
- [MDN: `SameSite` 쿠키](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Set-Cookie#samesitesamesite-value)
- [OWASP: CSRF를 막는 방법](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html)
- [Spring Security: CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
