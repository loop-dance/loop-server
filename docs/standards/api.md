---
date: 2027-01-02
notion: https://app.notion.com/p/445f4224351181f09ebee0d6906b2bb4
---

# API 응답 형식

웹과 서버가 주고받는 URL, 상태 코드, 요청과 응답의 형식을 정한다. 명세를 작성하고 바꾸는 절차는 [API 명세 규칙](https://app.notion.com/p/API-445f42243511805885bcdd3c757d5d53)을 따른다.

## 결정

### URL과 요청

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| URL | 자원의 복수형 이름을 쓰고 두 단어는 하이픈으로 잇는다. 하나뿐인 것은 `/lessons/{lessonId}/wish`, `/lessons/checked-at`처럼 단수로 쓴다. 운영자용은 앞에 `/admin`을 붙인다. 내 데이터는 `/members/me`, `/wishes`처럼 회원 ID 없이 쓴다. 버전은 붙이지 않는다. 예: `/lessons/{lessonId}`, `/song-wishes`, `/admin/lessons` | URL만 보고 대상과 권한을 안다. [URL](../adr/0050-url.md), [권한](../adr/0013-access-by-url.md) |
| 등록·수정·삭제 | POST, PUT, DELETE를 쓴다. PUT은 전체 필드를 받고 빠진 필드는 `null`로 저장한다. 수정 API를 만들 때는 수정 화면을 채울 조회 API(`GET /admin/lessons/{lessonId}`)도 만들고, 두 API의 필드 이름을 `songId`처럼 똑같이 맞춘다 | `null`이 항상 '값을 지운다'는 뜻이 된다. PATCH는 쓰지 않는다. [ADR](../adr/0047-put-only.md) |
| 운영자가 상태를 바꾸는 요청 | 휴강, 마감, 곡 공개처럼 상태가 바뀌는 것도 수정 요청(PUT)의 필드로 받는다. 무엇이 바뀌었는지는 서버가 이전 값과 비교해 알아낸다 | 휴강과 시간 변경을 한 번에 저장하고, 상태마다 API를 만들지 않는다. [ADR](../adr/0050-url.md) |
| 운영자용 API | 데이터마다 목록, 등록, 수정할 값 조회, 수정, 삭제를 `/admin/studios`처럼 만든다. 견본은 `AdminStudioController`다. 데이터는 이 API로만 입력하고 고친다. DB에 SQL로 직접 넣지 않는다 | 틀린 값을 저장하기 전에 막고, 무엇이 바뀌었는지 기록할 수 있다. [ADR](../adr/0068-admin-page.md) |
| 관리자 페이지가 생기기 전의 입력 | 처음 공개할 수업은 구글 시트를 읽어 `/admin` API로 한꺼번에 등록하는 프로그램으로 넣는다. 이미 등록한 줄은 건너뛴다. 휴강이나 시간 변경은 기획이 시트를 고치고 카카오톡으로 알리면, 서버 개발자가 `/admin` API로 그 수업만 고치고 앱에서 확인한 뒤 반영했다고 답한다 | 관리자 페이지를 기다리지 않고 수업을 넣는다. 시트만 고치면 앱은 바뀌지 않으므로 카카오톡으로 알리고 답을 받는다. [ADR](../adr/0068-admin-page.md) |
| 회원이 켜고 끄는 요청 | 켤 때는 PUT, 끌 때는 DELETE를 쓰고, 이미 그 상태면 성공으로 응답한다. 예: 찜은 `/lessons/{lessonId}/wish`, 내 설정은 `/members/me/{설정 이름}` | 버튼을 두 번 눌러도 오류가 보이지 않는다. [ADR](../adr/0050-url.md) |
| 그 밖의 동작 | 로그아웃처럼 등록·수정·삭제로 나타낼 수 없는 동작은 하는 일을 URL 끝에 붙여 POST로 요청한다. 로그인과 가입의 URL은 `/auth` 아래에 모은다. 예: `POST /auth/logout` | 동작마다 URL을 다르게 짓지 않는다. [ADR](../adr/0050-url.md) |

### 성공 응답

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 형식 | `{ "status": 200, "code": "SUCCESS", "message": "요청이 성공하였습니다.", "data": { … } }`로 감싼다. 성공 `code`는 `SUCCESS`, `message`는 `요청이 성공하였습니다.`로 통일한다. 돌려줄 데이터가 없으면 `data`는 `null`이다. 감싸는 일은 공통 코드가 하므로 Controller는 `data`에 들어갈 record만 반환하고, 상태 코드는 `@ResponseStatus`로 정한다 | 모든 응답의 형식이 같다. [ADR](../adr/0006-wrapped-response.md) |
| 상태 코드 | 조회는 200, 등록은 201과 새 ID `{ "id": 1 }`, 수정·삭제·상태 변경은 200과 공통 성공 본문(`data: null`)으로 응답한다. 204는 사용하지 않는다. 로그인 API의 응답은 [로그인](login.md)에 따로 있다 | 저장된 데이터는 조회 API에서만 돌려줘 응답 형식을 한 곳에서 관리한다. [ADR](../adr/0048-status-and-code.md) |
| 목록 | `{ "lessons": […] }`처럼 목록 배열에 이름을 붙인다. 계속 늘어나는 목록은 `PageParams`로 `page`(0부터 10000까지)와 `size`(기본 20, 최대 100)를 받고 `page`, `size`, `totalCount`, `hasNext`를 함께 돌려준다. 장르나 한 회원의 찜처럼 개수가 적은 목록은 한 번에 모두 주고, 정렬을 바꾸거나 일부만 골라 보여 주는 일은 웹이 한다. 운영자용 목록에도 같은 규칙을 적용한다. 예: `GET /admin/studios?keyword=성수&page=0` | 목록 API가 모두 같은 형식이 된다. [ADR](../adr/0046-offset-page.md) |
| 검색 조건의 항목 | 지역, 장르, 난이도, 가격, 시간대처럼 회원이 고르는 항목은 서버가 골라서 준다. 삭제하지 않았고 아직 시작하지 않은 수업이 하나라도 있는 항목만 주고, 휴강·마감된 수업도 센다. 회원이 지금 고른 다른 조건은 따지지 않는다. 견본은 `GET /genres`다 | 항목을 눌렀는데 볼 수업이 없는 일을 줄인다. 웹은 수업을 한 페이지씩만 받아 전체를 알 수 없다. [ADR](../adr/0070-filter-options.md) |
| 필드 | 값이 없어도 필드를 빼지 않고 `null`을, 목록이면 `[]`를 준다. 다른 자원의 값은 `"song": { "id": 1 }`처럼 묶는다. 수정 화면을 채우는 응답만 요청과 같은 `"songId": 1`로 준다. 시각은 `2027-01-16T19:30:00+09:00`, 날짜는 `2027-01-16`으로 준다 | 웹이 필드가 있는지 확인하지 않아도 되고, 브라우저의 시간대와 관계없이 같은 시각이 보인다. [시각](../adr/0002-korean-time.md) |

### 오류 응답

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 형식 | `{ "status", "code", "message", "errors" }`로 준다. 웹은 `code`로 구분하고, 입력란별 오류는 `errors`의 `field`로 찾는다 | 문구를 바꿔도 웹의 분기 코드가 그대로다. [ADR](../adr/0006-wrapped-response.md) |
| 상태 코드 | 요청 값만 봐도 틀렸거나 함께 보낸 ID끼리 맞지 않으면 400, 로그인이 필요하면 401, 운영자가 아니면 403, 없거나 다른 회원의 데이터면 404(요청 본문에 적은 ID가 없을 때도 같다), 값은 맞지만 지금 저장된 데이터 때문에 할 수 없으면 409, 외부 서비스가 실패하면 503이다 | 상태 코드만 보고 원인의 종류를 안다. [ADR](../adr/0048-status-and-code.md) |
| 409의 `code` | 같은 데이터가 이미 있으면 `STUDIO_ALREADY_EXISTS`, 다른 데이터가 사용 중이면 `STUDIO_IN_USE`, 상태 때문이면 `LESSON_CANCELED`처럼 그 상태, 동시에 저장해 충돌하면 `CONFLICT`다 | 웹은 앞의 두 가지면 입력하던 값을 남겨 두고, 나머지면 화면을 다시 불러온다. [ADR](../adr/0048-status-and-code.md) |
| 새 `code`를 만들 때 | 웹이 보여 줄 문구나 할 일이 기존 `code`와 다를 때만 만들고 웹 담당자에게 알린다. 로그에서만 구분할 원인은 `new BusinessException(code, "kakao 400 KOE010", e)`처럼 두 번째 값으로 넘긴다 | 웹이 구분하지 않는 `code`가 늘지 않는다. [ADR](../adr/0048-status-and-code.md) |
| 화면에 보여 줄 문구 | 기획이 정한 문구가 있으면 웹이 그 문구를 쓰고, 없으면 서버의 `message`를 보여 준다. `message`는 `휴강된 수업이에요.`처럼 그대로 보여 줘도 되는 문장으로 쓴다. 웹은 `errors`의 문구를 화면에 보여 주지 않는다 | 같은 오류도 화면마다 문구가 다를 수 있고, 서버는 어느 화면인지 모른다. [ADR](../adr/0048-status-and-code.md) |

## 예시

```text
GET /lessons?page=0&size=20  → 200
{
  "status": 200,
  "code": "SUCCESS",
  "message": "요청이 성공하였습니다.",
  "data": {
    "lessons": [ { "id": 1, "startsAt": "2027-01-16T19:30:00+09:00", "song": null, "wished": false, … } ],
    "page": 0, "size": 20, "totalCount": 57, "hasNext": true
  }
}

POST /admin/lessons          → 400  시작 시각의 형식이 틀렸다
{
  "status": 400,
  "code": "INVALID_REQUEST",
  "message": "요청 값이 올바르지 않아요.",
  "errors": [ { "field": "startsAt", "message": "형식이 올바르지 않습니다" } ]
}

PUT /lessons/1/wish          → 409  휴강한 수업이다
{
  "status": 409,
  "code": "LESSON_CANCELED",
  "message": "휴강된 수업이에요.",
  "errors": []
}
```
