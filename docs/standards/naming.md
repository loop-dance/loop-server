---
date: 2026-12-30
notion: https://app.notion.com/p/445f4224351181a69bc1df97f640df11
---

# 네이밍 규칙

코드, DB, API, 설정의 이름을 지을 때 찾아본다. 기획 용어의 영문 이름은 [용어표](../terms.md), 테스트 이름은 [테스트와 자동 검사](test.md), URL은 [API 응답 형식](api.md)에 있다.

## 결정

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 기획 용어 | [용어표](../terms.md)에 있는 영문 이름만 쓴다. 표에 없으면 코드를 작성하기 전에 추가한다 | 같은 수업을 `lesson`과 `class`로 다르게 쓰지 않는다. [ADR](../adr/0008-shared-glossary.md) |
| boolean 값 | 필드, 컬럼, JSON에서 `canceled`, `wished`처럼 쓰고 저장하는 값의 이름에는 `is`를 붙이지 않는다. `is`는 `isSubstituted(now)`처럼 판단하는 메서드에만 붙인다 | 저장된 값인지 계산한 결과인지 이름으로 구분된다. [ADR](../adr/0025-name-form.md) |
| 시각과 날짜 | 시각은 `startsAt`처럼 `At`으로, 날짜는 `startDate`처럼 `Date`로 끝낸다 | 이름만 보고 시각인지 날짜인지 안다. [ADR](../adr/0025-name-form.md) |
| Swagger에 나오는 이름 | Controller 메서드, DTO, enum의 이름은 다른 도메인과도 겹치지 않게 짓는다 | 웹이 Swagger로 만드는 타입의 이름이 겹치면 서로 다른 두 타입이 하나로 합쳐진다. [ADR](../adr/0049-swagger.md) |

## 이름표

중괄호 `{ }` 안을 실제 이름으로 바꿔 쓴다.

### 클래스와 메서드

| 대상 | 형식 | 예 |
| --- | --- | --- |
| 클래스 | `{대상}{역할}`. 역할은 `Controller`, `Service`, `Job`, `Repository`, `QueryRepository`(QueryDSL 조회), `Conditions`(함께 쓰는 조회 조건), `ErrorCode`, `Client`, `Properties` | `LessonService`, `KakaoClient`, `NotificationJob` |
| 운영자용 클래스와 조회 | Controller, Service, 조회 응답(목록 포함)은 앞에 `Admin`을, 조회 메서드는 `get` 뒤에 `Admin`을 붙인다 | `AdminLessonController`, `AdminLessonDetailResponse`, `getAdminLesson` |
| 운영자용 등록·수정·삭제 | 메서드와 요청 DTO에는 `Admin`을 붙이지 않는다. 사용자용과 이름이 겹칠 때만 붙인다 | `createLesson`, `UpdateLessonRequest` |
| Controller와 Service의 메서드 | `get`, `create`, `update`, `delete`나 하는 일을 나타내는 동사로 시작한다 | `getLessons`, `createWish`, `withdraw` |
| Repository의 메서드 | `find`, `findAll`(여러 개), `exists`, `count`, `delete`로 시작한다 | `findAllByMemberIdOrderById`, `findAllLessonIds` |
| 엔티티의 메서드 | 값을 바꾸는 메서드는 하는 일을 나타내는 동사로, 검증하고 예외를 던지는 메서드는 `check`로 시작한다 | `reschedule`, `checkTime` |
| 응답을 만드는 메서드 | 엔티티 하나만 받으면 `from`, 다른 값도 받으면 `of`. ID나 목록을 감싸기만 하는 응답은 `from`이나 `of`를 만들지 않고 `new`를 쓴다 | `StudioResponse.from(studio)`, `LessonDetailResponse.of(lesson, …)` |
| Map 변수 | `{값}By{키}` | `genresByLessonId` |

### DTO와 오류 코드

| 대상 | 형식 | 예 |
| --- | --- | --- |
| 요청 | `{동작}{대상}Request` | `UpdateLessonRequest`, `SearchLessonRequest` |
| 등록 API의 응답 | `Create{대상}Response` | `CreateLessonResponse` |
| 목록 전체와 그 안의 하나 | `{대상}ListResponse`, `{대상}SummaryResponse` | `LessonListResponse`, `LessonSummaryResponse` |
| 상세 화면과 수정 화면의 응답 | `{대상}DetailResponse` | `LessonDetailResponse`, `AdminStudioDetailResponse` |
| 사용자용 응답의 모양이 하나뿐일 때 | `Summary`나 `Detail` 없이 `{대상}Response`. 상세 화면이 없는 장르와 배너가 그렇다 | `GenreResponse`, `BannerResponse` |
| 서버 안에서만 쓰는 값 | 이름에 `Request`나 `Response`를 붙이지 않는다 | `KakaoProfile`, `LoginResult` |
| 오류 코드 | `{대상}_{상황}` | `LESSON_NOT_FOUND`, `LESSON_CANCELED` |

### DB와 설정

| 대상 | 형식 | 예 |
| --- | --- | --- |
| 테이블 | 복수형. 두 테이블을 연결하는 중간 테이블은 두 대상의 이름을 밑줄로 잇는다 | `lessons`, `lesson_dancers` |
| 컬럼 | Java 필드와 같은 이름을 스네이크 케이스로 쓴다. 외래 키는 `{대상}_id` | `starts_at`, `studio_id` |
| 제약과 인덱스 | `{종류}_{테이블}_{내용}`. 유니크 `uk`, 외래 키 `fk`, 체크 `ck`, 인덱스 `idx` | `uk_wishes_member_lesson`, `idx_wishes_lesson_id` |
| 설정값과 환경변수 | 설정값은 `loop.`으로 시작해 단어를 하이픈으로 잇고, 환경변수는 대문자와 밑줄로 쓴다 | `loop.login.secure-cookie`, `LOGIN_SECRET` |
