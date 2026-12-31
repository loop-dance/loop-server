---
date: 2026-12-30
notion: https://app.notion.com/p/445f4224351181ae8b10ebc87991f91a
---

# Spring 코드 작성

기능을 개발할 때 코드를 어디에 두고 각 클래스가 무엇을 맡는지 정한다. 새 코드는 아래 견본과 같은 모양으로 작성하고, 견본과 이 문서에 없는 것은 Spring 공식 문서의 방식을 따른다.

## 견본

만들려는 것과 비슷한 코드를 먼저 열어 보고 시작한다. ERD를 다시 정하는 동안 견본 코드를 `develop`에서 뺐으므로 [빼기 전 커밋 `37fbccb`](https://github.com/loop-dance/loop-server/tree/37fbccb6568545a11e6226336ebbdf126ea582d1)에서 연다. 다른 표준 문서가 가리키는 견본, 공통 코드, `ArchitectureTest` 같은 검사도 모두 그 커밋에 있다. 테이블과 컬럼은 옛 설계이므로 코드의 모양만 따른다.

| 만들 것 | 견본 |
| --- | --- |
| 목록과 상세 조회 | `LessonController`, `LessonService`, `LessonQueryRepository` |
| 운영자용 목록·등록·수정·삭제 | `AdminStudioController`, `AdminStudioService`, `StudioQueryRepository`, `Studio` |
| 행을 지우지 않는 삭제(소프트 딜리트) | `AdminLessonService.deleteLesson`, `LessonRepository` |
| 찜처럼 켜고 끄는 기능 | `WishController`, `WishService`, `WishRepository` |
| 목록에 다른 도메인의 값 합치기 | `LessonSummaryService` |
| 외부 API 호출 | `KakaoClient`, `KakaoClientTest` |
| 외부 API를 호출하고 DB에도 저장하는 기능 | `MemberWithdrawalService`(호출), `MemberService`(저장) |
| 알림처럼 요청이 끝난 뒤 할 일 | [외부 API와 후속 작업](external.md)의 예시 |
| API 테스트와 단위 테스트 | `WishApiTest`, `LessonTest` |

## 결정

### 코드를 두는 위치

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 패키지 | `domain/{도메인}` 아래에 `controller`, `service`, `repository`, `entity`, `dto`, `error`, `client` 가운데 필요한 것만 만든다. 도메인과 관계없는 공통 코드만 `global`에 둔다 | 기능 하나를 고칠 때 한 패키지만 보면 된다. [ADR](../adr/0001-domain-folders.md) |
| 도메인을 고르는 기준 | 저장하는 API는 저장하는 테이블의 도메인에, 조회는 찾거나 세는 대상의 도메인에 둔다. 예: `/lessons/{lessonId}/wish`는 찜을 저장하고 `/wishes`는 내 찜을 찾으므로 `wish`, 댄서별 수업 수를 구하는 조회는 세는 것이 수업이므로 `lesson`. `lesson_genres` 같은 중간 테이블은 수업과 함께 등록하고 고치므로 `lesson`에 둔다. 도메인 이름은 [용어표](../terms.md)에 있는 것만 쓴다 | 같은 기능의 코드가 두 패키지에 생기지 않는다. [ADR](../adr/0001-domain-folders.md) |
| 다른 도메인의 데이터 | 조회는 그 도메인의 Repository를 직접 호출하고, 등록·수정·삭제는 그 도메인의 Service를 호출한다. 예외로, 수업 카드 목록은 직접 조회하지 않고 `LessonSummaryService`를 호출해 만든다 | 수업과 찜처럼 서로 조회하는 두 Service가 서로를 주입받으면 서버가 시작되지 않는다. [ADR](../adr/0016-cross-domain.md) |
| Service를 나누는 기준 | 도메인마다 하나로 시작한다. 운영자 기능(`AdminLessonService`), 테이블과 요청을 거절하는 조건이 모두 다른 기능(수업 찜과 곡 찜), 외부 API를 호출하는 기능, 여러 Service가 함께 쓰는 로직(`LessonSummaryService`)은 따로 만든다 | 고치는 이유가 다른 코드를 섞지 않는다. [ADR](../adr/0022-split-service.md) |
| Service의 형태 | 클래스 하나로 만든다. 인터페이스와 `ServiceImpl`로 나누지 않는다 | Service의 구현이 하나뿐이라, 인터페이스를 만들면 파일만 늘어난다. [ADR](../adr/0019-no-service-interface.md) |

### 클래스가 맡는 일

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| Controller | 요청을 받아 Service 메서드 하나를 호출하고 결과를 그대로 반환한다. Repository를 호출하지 않는다. 로그인 쿠키를 만들고 지우는 일만 Controller에서 더 하고, 로그아웃처럼 쿠키를 지우기만 하는 요청은 Service를 호출하지 않는다 | 조회와 판단이 Service 한 곳에 모인다. [ADR](../adr/0001-domain-folders.md) |
| 요청과 응답 | record로 만든다. 요청 record는 그대로 Service에 넘기고, 응답 record는 Service 안에서 만든다. 엔티티를 응답하지 않는다 | 테이블을 바꿔도 API 응답이 바뀌지 않는다. [ADR](../adr/0021-record-dto.md) |
| 값 하나의 검증 | 필수 여부, 길이, 범위는 요청 DTO의 어노테이션으로 검증한다. 길이는 SQL의 컬럼과 똑같이 적고(`text` 컬럼의 최대 길이는 DTO에서만 정한다), 숫자와 참·거짓은 `Integer`, `Boolean`으로 받는다 | 검증을 빠뜨린 잘못된 값은 DB까지 가서 500이 된다. `int`로 받으면 요청에 없는 값이 0으로 저장된다. [ADR](../adr/0024-validation.md) |
| 다른 값과 비교하는 검증 | 엔티티의 값끼리 비교하면 엔티티에서(예: 종료 시각이 시작 시각보다 늦은지 보는 `Lesson.checkTime`), DB를 조회하거나 검색 조건끼리 비교해야 하면 Service에서 검증하고, 틀린 요청은 오류 코드로 거절한다 | 검증을 엔티티에 두면 등록과 수정에서 똑같이 검증된다. [ADR](../adr/0024-validation.md) |
| 요청의 문자열 | JSON 본문의 문자열은 공통 코드가 앞뒤 공백을 지우고, 비어 있으면 `null`로 바꿔 DTO에 담는다. DTO나 Service에서 다시 다듬지 않는다. 쿼리로 받는 검색어는 요청 record의 생성자에서 `SearchText.normalize`로 바꾼다 | 비운 입력란이 어느 API에서나 `null`로 저장된다. [ADR](../adr/0059-request-text.md) |
| 업무 규칙 | 엔티티의 값만으로 판단할 수 있으면 엔티티의 메서드로 만든다. 예: `lesson.statusAt(now)` | 같은 조건문이 여러 Service에 생기지 않는다. [ADR](../adr/0017-entity-rules.md) |
| 트랜잭션 | Service 클래스에 `@Transactional`을 한 번 붙인다. 메서드에는 붙이지 않고 `readOnly`도 쓰지 않는다. 외부 API를 호출하는 Service와 `Job`에는 클래스에도 붙이지 않고, 저장은 다른 Service에 맡긴다 | 클래스의 `@Transactional`을 빠뜨리면 엔티티를 고쳐도 오류 없이 저장되지 않는다. 외부 API를 호출하는 곳에 트랜잭션이 없으면 외부 응답을 기다리는 동안 DB 커넥션을 붙잡지 않는다. [ADR](../adr/0023-transaction.md) |
| 예외 | `throw new BusinessException(LessonErrorCode.LESSON_NOT_FOUND)`처럼 던진다. 던진 예외를 응답으로 바꾸고 로그를 남기는 일은 `GlobalExceptionHandler`가 한다 | 오류마다 예외 클래스를 만들지 않는다. [ADR](../adr/0014-business-exception.md) |
| 값이 없을 수 있을 때 | 필드, 파라미터, 반환값에 `org.jspecify.annotations.Nullable`을 붙인다. `@Nullable`인 값이 `null`인지 확인하지 않고 쓰면 컴파일이 실패한다. `Optional`은 결과가 없을 수 있는 메서드의 반환값에만 쓴다 | Swagger와 웹의 타입에도 `null` 가능 여부가 표시된다. [ADR](../adr/0020-nullable.md), [컴파일 검사](../adr/0063-nullaway.md) |
| Lombok과 의존성 주입 | `@Getter`, `@RequiredArgsConstructor`, `@NoArgsConstructor(access = PROTECTED)`, `@Slf4j`만 쓴다. 의존성은 `private final` 필드로 선언한다 | setter와 builder로 잘못된 엔티티가 만들어지지 않는다. [Lombok](../adr/0018-lombok.md), [주입](../adr/0015-constructor-injection.md) |

### 권한과 문서

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 누가 호출할 수 있는지 | `/admin/**`은 운영자만, 나머지는 로그인한 회원만 호출할 수 있다. 비회원에게 여는 URL만 `SecurityConfig`와 `CommonApiTest`의 목록에 추가한다 | 새 API를 만들고 목록에 추가하지 않으면 비회원은 호출할 수 없다. [ADR](../adr/0013-access-by-url.md) |
| 회원의 데이터 | 조회·수정·삭제 조건에 로그인한 회원의 ID를 넣는다. 회원 ID를 URL이나 요청으로 받지 않는다(로컬 전용 로그인은 예외). 결과가 없으면 404로 응답한다 | ID를 바꿔 다른 회원의 데이터를 보는 것을 막는다. [ADR](../adr/0013-access-by-url.md) |
| Swagger | Controller에 `@Tag`, 메서드에 `@Operation(summary, description)`을 붙이고 `description`에는 그 API의 Service가 던지는 오류 코드를 모두 적는다. 로그인이나 입력값 오류처럼 모든 API에서 나는 것은 적지 않는다. 필드의 뜻은 노션의 API 명세에만 적는다 | Swagger 문서의 나머지 내용은 코드에서 자동으로 만들어진다. [ADR](../adr/0049-swagger.md) |
| 새로 도입할 때 | 라이브러리, AOP, Interceptor, 이벤트, `@Async`, 위에 없는 패키지는 코드를 쓰기 전에 이슈에 이유를 적고 다른 서버 개발자 한 명이 동의하면 쓴다. 캐시는 [DB 성능 관리와 캐시](https://app.notion.com/p/DB-445f42243511818aa310d374cf53889b)에 따라 세 명이 합의한 뒤 쓴다 | PR을 승인 없이 합치므로, 도입할지를 PR에서 논의하면 늦다. [ADR](../adr/0057-merge-without-approval.md) |

## 예시

찜하기 API의 Controller와 Service다.

```java
// domain/wish/controller/WishController.java
@Operation(
        summary = "찜하기",
        description = "이미 찜했으면 그대로 204. 없거나 삭제한 수업은 LESSON_NOT_FOUND, 마감된 수업은 LESSON_CLOSED, 휴강된 수업은 LESSON_CANCELED, 종료된 수업은 LESSON_ENDED")
@PutMapping("/lessons/{lessonId}/wish")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void createWish(@AuthenticationPrincipal LoginMember member, @PathVariable Long lessonId) {
    wishService.createWish(member.memberId(), lessonId);
}

// domain/wish/service/WishService.java. @Transactional은 클래스에 붙어 있다
public void createWish(Long memberId, Long lessonId) {
    // 찜 버튼을 빠르게 두 번 눌러도 두 요청을 차례로 처리해 둘 다 성공한다
    Member member = memberRepository.findByIdForUpdate(memberId)
            .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHENTICATED));
    // 이미 찜했으면 마감된 뒤에도 성공이다
    if (wishRepository.existsByMemberIdAndLessonId(memberId, lessonId)) {
        return;
    }
    Lesson lesson = lessonRepository.findByIdAndDeletedAtIsNull(lessonId)
            .orElseThrow(() -> new BusinessException(LessonErrorCode.LESSON_NOT_FOUND));
    switch (lesson.statusAt(LocalDateTime.now(clock))) {
        case DELETED -> throw new BusinessException(LessonErrorCode.LESSON_NOT_FOUND);
        case ENDED -> throw new BusinessException(LessonErrorCode.LESSON_ENDED);
        case CANCELED -> throw new BusinessException(LessonErrorCode.LESSON_CANCELED);
        case CLOSED -> throw new BusinessException(LessonErrorCode.LESSON_CLOSED);
        case OPEN -> wishRepository.save(Wish.create(member, lesson));
    }
}
```
