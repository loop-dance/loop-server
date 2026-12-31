---
date: 2026-12-30
notion: https://app.notion.com/p/446f42243511812587b2eb936bcf7200
---

# 로그 작성과 문제 찾기

기능을 개발하면서 로그를 남길 때와, 로그로 문제의 원인을 찾을 때 적용한다. 로그를 모으고 알림을 받는 설정은 [모니터링과 장애 대응](monitoring.md)을 따른다.

## 결정

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 자동으로 남는 로그 | 요청마다 한 줄, 500과 503이 된 예외, 0.2초 넘게 걸린 SQL은 공통 코드가 남긴다. 기능을 개발하는 사람은 이 로그를 따로 남기지 않는다 | 로그가 빠지는 API가 없다. [ADR](../adr/0040-request-log.md) |
| 직접 남길 때 | 예외를 잡고 처리를 계속할 때와 `Job`이 실패했을 때만 남긴다. 사람이 확인해야 하는 실패는 `error`, 서버가 자동으로 다시 시도하는 실패는 `warn`을 쓴다 | 이 두 가지는 자동으로 남지 않는다. `error`는 Sentry(오류를 모아 알려 주는 서비스)로 가서 [알림](monitoring.md)이 된다. [ADR](../adr/0005-cloudwatch-and-sentry.md) |
| 작성 방법 | `log.atWarn().addKeyValue("notificationId", id).setCause(e).log("알림 발송 실패")`처럼 ID는 `addKeyValue`로, 예외는 `setCause`로 넘긴다 | ID로 검색할 수 있고 예외가 난 위치까지 남는다. [ADR](../adr/0040-request-log.md) |
| 남기지 않는 것 | 토큰, 쿠키, 전화번호, 닉네임, 검색어, 요청과 응답의 본문. 회원은 `memberId`로만 적는다 | 로그는 서버 개발자 모두가 보고 30일 동안 남는다. [ADR](../adr/0040-request-log.md) |
| 개발 중에 잠깐 볼 때 | `log.debug(…)`를 쓰고 커밋하기 전에 지운다 | `debug` 로그는 로컬과 실패한 테스트에서만 출력된다 |

## 문제를 찾을 때

요청이 끝날 때 남는 `요청 끝` 로그부터 찾는다. 로컬에서는 서버를 실행한 터미널에, 테스트에서는 이 로그가 실패 원인 바로 아래에 나온다. 개발 서버와 운영 서버의 로그는, 웹 개발자에게서 응답 헤더 `X-Request-Id`의 값을 받아 CloudWatch의 Logs Insights에서 `filter requestId = "받은 값"`으로 검색한다.

| 증상 | 확인할 것 |
| --- | --- |
| 오류 응답이 왔다 | `code`는 오류 코드, `thrownAt`은 오류가 난 파일과 줄이다. `thrownAt`이 없으면 우리 코드에 오기 전에 거절된 요청이다 |
| 403인데 `code`가 없다 | 웹 주소가 환경변수 `WEB_ORIGINS`에 있는지 본다. 없으면 CORS 검사에서 거절된다 |
| 401이 왔다 | `loginCookie=rejected`면 쿠키가 만료됐거나 잘못됐다. `memberId`가 있으면 탈퇴한 회원이다. `loginCookie=rejected`와 `memberId`가 둘 다 없으면 쿠키가 오지 않은 것이므로 [로그인](login.md)의 '웹에서 할 일'을 본다 |
| `CONFLICT`가 왔다 | `constraint`가 있으면 그 이름의 제약에 걸렸다. `uk_`로 시작하면 값이 중복됐고, `fk_`로 시작하면 참조하려던 데이터가 그사이 지워졌다. `constraint`가 없으면 다른 사람이 먼저 수정해 `version`이 달라졌거나, 두 요청이 서로의 잠금을 기다려 DB가 하나를 취소했다 |
| 500이나 503이 왔다 | 같은 요청 ID의 `ERROR` 로그에 원인이 있다 |
| 성공했는데 저장되지 않았거나 값이 이상하다 | 로컬에서 같은 요청을 보내 실행된 SQL(`SQL`)과 값(`bind`)을 본다. `insert`나 `update`가 없으면 Service에 `@Transactional`이 있는지 확인한다 |
| 느리다(`ms`가 크다) | `queries`가 많으면 반복문 안에서 조회하고 있다. `queries`가 적으면 같은 요청 ID의 `SQL_SLOW` 로그에서 오래 걸린 SQL을 찾는다 |
| 웹에는 실패, 로그에는 성공으로 남았다 | `ms`가 10000을 넘었는지 본다. 웹의 수업 목록은 10초가 지나면 실패로 표시하지만 서버는 끝까지 처리한다 |

## 예시

휴강한 수업을 찜했을 때 로컬에 나오는 로그다. 대괄호 안은 요청 ID의 앞 8자다. `WishService.java`의 56번째 줄에서 `LESSON_CANCELED`로 거절됐다.

```text
03:10:58.790 DEBUG [c9ca6fb9] SQL select … from lessons l1_0 where l1_0.id=?
03:10:58.790 TRACE [c9ca6fb9] bind binding parameter (1:BIGINT) <- [5]
03:10:58.807 INFO  [c9ca6fb9] RequestLogFilter 요청 끝 method=PUT path=/lessons/5/wish status=409 ms=108 queries=3 code=LESSON_CANCELED thrownAt=WishService.java:56 memberId=1
```
