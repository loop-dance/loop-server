---
date: 2027-01-02
notion: https://app.notion.com/p/446f4224351181f5b81bc10d2862ac9e
---

# 로그인 정보는 HttpOnly 쿠키로 주고받는다

## 배경

로그인한 뒤의 요청마다 웹이 로그인 정보를 함께 보내야 한다. 브라우저가 자동으로 보내는 쿠키를 쓸지, 웹 코드가 로그인 정보를 저장했다가 헤더에 넣어 보낼지에 따라 웹 개발자가 할 일과 막아야 할 공격이 달라진다. 쿠키를 쓰면 다른 사이트가 사용자 모르게 우리 서버에 요청을 보내는 공격(CSRF)을 어떻게 막을지도 정해야 한다.

- 이전 결정: 웹과 서버를 같은 도메인 아래의 다른 주소에 둔다
- 다시 정한 이유: 도메인을 사기 전에 Vercel이 준 주소로 웹을 먼저 배포해 시험한다. 그 주소에서 서버를 직접 부르면 다른 사이트라 쿠키가 붙지 않는다
- 지운 값: [로그인](../standards/login.md)의 `loop.com`과 `api.loop.com`

판단 기준: 웹에 악성 스크립트가 들어왔을 때 로그인 정보를 가져갈 수 있는지, 다른 사이트가 보낸 요청이 거절되는지, 웹에서 작성할 코드의 양, 도메인을 사기 전에도 배포한 웹에서 로그인되는지

## 결정

`HttpOnly`, `Secure`, `SameSite=Lax`를 붙인 쿠키로 주고받는다. `HttpOnly`가 있으면 웹의 JavaScript가 쿠키를 읽을 수 없어, 악성 스크립트가 들어와도 로그인 정보 자체를 가져가지는 못한다. 웹은 요청에 `credentials: "include"`만 붙이면 된다.

웹은 서버를 직접 부르지 않고 웹 주소의 `/api`로 부른다. 웹을 배포한 Vercel이 `/api`를 떼고 서버로 넘긴다(rewrite). 브라우저에는 웹과 서버가 같은 주소로 보여 쿠키가 붙는다. 브라우저가 보는 경로는 `/api/auth/kakao`이고 서버가 보는 경로는 `/auth/kakao`라서, 쿠키의 `Path`는 `/`로 적는다. 나중에 도메인을 사서 바꿔도 웹 코드와 서버의 API는 그대로다. Vercel이 API 요청을 넘기는 용도로 안내하는 기능이다.

Spring Security의 CSRF 토큰(우리 웹에서 온 요청인지 확인하려고 함께 보내는 값)은 쓰지 않는다. OWASP(웹 보안 지침을 만드는 단체)는 `SameSite` 하나만 믿지 말고 다른 방법과 함께 쓰라고 권하므로, 아래 두 가지로 CSRF를 막는다.

- `SameSite=Lax`이면 다른 사이트에서 보낸 등록·수정·삭제 요청에 쿠키가 붙지 않는다.
- 같은 도메인 아래의 다른 주소(`other.loop.com`)에서 보낸 요청에는 쿠키가 붙는다. 이 요청은 서버의 CORS 검사(허용한 웹 주소에서 온 요청인지 확인하는 검사)가 `WEB_ORIGINS`에 없는 주소인 것을 보고 403으로 거절한다.

다른 사이트와 같은 도메인의 다른 주소 두 경우 모두, 브라우저에서 로그아웃, 찜하기, 탈퇴 요청을 서버에 직접 보내 모두 실패하는 것을 확인했다. Vercel을 거친 요청은 아직 확인하지 않았다. 다른 사이트의 링크를 누르기만 해도 조회(GET) 요청이 쿠키와 함께 실행되므로, 위의 두 방법은 GET 요청을 막지 못한다. 그래서 지킬 것이 세 가지 있다.

- GET API에서 데이터를 바꾸지 않는다
- `SameSite`를 `None`으로 바꾸지 않는다
- `WEB_ORIGINS`에는 우리 웹의 주소만 정확히 적는다. `*.loop.com`처럼 넓게 적지 않는다

## 후보 비교

### 로그인 정보를 어디에 둘까

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`HttpOnly` 쿠키** (선택) | JavaScript가 읽을 수 없다. 저장과 전송을 브라우저가 한다 | 브라우저에서 웹과 서버가 같은 사이트로 보여야 한다. CSRF를 막는 설정이 필요하다 |
| `localStorage`에 두고 `Authorization` 헤더로 전송 | 도메인이 달라도 된다. 자동으로 전송되지 않아 CSRF가 생기지 않는다 | 악성 스크립트가 토큰을 읽어 다른 곳에서 쓸 수 있다. 모든 요청에 헤더를 넣는 코드가 필요하다 |
| 웹의 메모리에만 둔다 | 저장된 것이 없어 훔치기 어렵다 | 새로고침하면 토큰이 사라져, 토큰을 다시 받아 올 때 쓸 쿠키가 결국 필요하다 |

### 웹이 서버를 어느 주소로 부를까

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **웹 주소의 `/api`로 부르고 Vercel이 서버로 넘긴다** (선택) | 도메인을 사기 전에도 배포한 웹에서 로그인된다. 도메인을 바꿔도 웹 코드가 그대로다 | 모든 API 요청이 Vercel의 사용량에 들어간다. 무료 요금제의 한도를 넘으면 최대 30일 동안 웹이 멈출 수 있다 |
| 도메인을 사서 `loop.com`과 `api.loop.com`으로 나눈다(이전 결정) | API 요청이 Vercel을 거치지 않는다 | 도메인을 살 때까지 배포한 웹에서 로그인되지 않는다. 웹과 서버의 IP가 달라 Safari가 쿠키를 7일까지만 보관할 수 있다 |
| Vercel 주소에서 서버 주소를 직접 부른다 | 설정할 것이 없다 | 다른 사이트로 가는 요청이라 `SameSite=Lax` 쿠키가 붙지 않는다 |

### 다른 사이트가 보낸 요청을 어떻게 막을까

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`SameSite=Lax`와 CORS** (선택) | CSRF를 막으려고 웹과 서버에 작성할 코드가 없다 | GET API에서 데이터를 바꾸거나 `WEB_ORIGINS`를 넓게 적으면 CSRF를 막지 못한다 |
| CSRF 토큰 | CORS 설정을 잘못해도 CSRF를 막는다. Spring Security가 권장하는 방법이다 | 웹이 토큰을 받아 두었다가 요청마다 헤더에 넣어야 한다. 웹이 토큰을 빠뜨리면 서버가 403으로 거절한다 |
| `SameSite=Strict` | 다른 사이트의 링크로 들어온 첫 요청에도 쿠키가 붙지 않는다 | 우리 API는 웹 페이지가 열린 뒤에 웹이 호출하므로, `Strict`가 `Lax`보다 더 막아 주는 요청이 거의 없다 |

## 트레이드오프

- 도메인 없이 바로 배포하는 대신 Vercel에 `/api`를 넘기는 설정을 추가하고 사용량을 확인해야 한다. 로컬의 `localhost`에서는 웹 개발 서버가 같은 일을 한다.
- Vercel이 응답을 저장해 다른 사람에게 주지 않도록, Spring Security가 모든 응답에 붙이는 `Cache-Control: no-store`를 끄지 않는다.
- Vercel이 `Set-Cookie`와 `Origin` 헤더를 그대로 넘기는지는 문서에서 찾지 못했다. 웹을 처음 배포한 날 로그인과 찜하기가 되는지, `WEB_ORIGINS`에 없는 주소를 `Origin`으로 보낸 요청이 403인지 확인한다.
- CSRF를 막는 코드를 작성하지 않는 대신 GET API, `SameSite`, `WEB_ORIGINS`에 관한 위의 세 가지를 지켜야 한다. 이 세 가지를 어기는 변경은 자동으로 검사하지 않으므로 리뷰에서 확인한다.
- 우리 도메인 아래의 다른 사이트가 우리 쿠키를 다른 값으로 덮어쓰는 것은 막지 못한다. 쿠키 이름 앞에 `__Host-`를 붙이면 막을 수 있지만, https에서만 저장되어 로컬에서는 다른 이름을 써야 한다. 지금은 우리 도메인 아래에 다른 사람의 사이트가 없어 `__Host-`를 붙이지 않는다.

## 다시 볼 때

- Vercel이 쿠키를 넘기지 않거나 사용량이 무료 한도에 가까워질 때
- 웹을 Vercel이 아닌 곳에 배포하거나 모바일 앱을 만들게 될 때
- 우리 도메인 아래에 외부 서비스나 다른 사람이 내용을 올리는 사이트를 연결하게 될 때

## 참고

- [Vercel: 요청을 다른 서버로 넘기기](https://vercel.com/docs/rewrites), [캐시](https://vercel.com/docs/cdn-cache), [무료 요금제의 한도](https://vercel.com/docs/plans/hobby)
- [WebKit: Safari가 쿠키의 기간을 줄이는 경우](https://webkit.org/tracking-prevention/)
- [MDN: `Origin` 헤더](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Origin)
- [MDN: `SameSite` 쿠키](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Set-Cookie#samesitesamesite-value)
- [OWASP: CSRF를 막는 방법](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html)
- [Spring Security: CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
