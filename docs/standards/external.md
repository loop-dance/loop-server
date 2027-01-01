---
date: 2027-01-02
notion: https://app.notion.com/p/445f422435118172b23fccef748aef1b
---

# 외부 API와 후속 작업

카카오처럼 다른 회사의 API를 호출하거나, 알림 발송처럼 요청이 끝난 뒤 실행할 일(후속 작업)을 만들 때 적용한다.

## 결정

### 외부 API 호출

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 호출하는 코드 | 그 API를 처음 쓰는 도메인의 `client` 패키지에 `{업체}Client`를 만들고 `RestClient`로 호출한다. 다른 도메인에서도 필요하면 새로 만들지 않고 그 Client를 호출한다(예: 탈퇴가 `KakaoClient`의 연결 끊기를 호출). 같은 업체라도 로그인과 메시지처럼 용도가 다른 API는 `KakaoMessageClient`처럼 용도를 붙여 나눈다. 업체의 응답은 Client 안의 `private record`로 받아 우리 `dto`로 바꿔 반환한다. 응답을 기다리는 시간은 공통 설정(3초)을 그대로 쓰고, `Job`만 호출하는 API는 이 대기 시간을 1분 안에서 늘려도 된다 | 업체의 형식이 바뀌어도 이 파일만 고친다. [ADR](../adr/0042-rest-client.md) |
| 실패했을 때 | Client가 예외를 잡아 `EXTERNAL_SERVICE_UNAVAILABLE`(503)로 바꿔 던진다. 만료된 인가 코드(카카오 로그인 때 받는 일회용 코드)처럼 사용자가 보낸 값이 원인이면 그 도메인의 오류 코드로 바꾼다. 사용자의 요청을 처리하는 중에는 재시도하지 않는다 | 웹은 503이면 '잠시 뒤 다시 시도'만 안내하면 된다. 재시도하면 사용자가 그만큼 더 기다린다. [ADR](../adr/0042-rest-client.md) |
| 실제로 발송되거나 비용이 드는 API | `enabled` 설정을 만들어 `application.yml`에는 `true`를, `local`·`test`·`dev` 파일에는 `false`를 적는다. `enabled`가 `true`면 Client는 업체의 API를 호출해 업체가 준 발송 번호를 반환하고, `false`면 호출하지 않고 빈 `Optional`을 반환한다. 개발하면서 이미 발송된 알림을 화면에서 확인해야 하면 그런 알림 행을 `R__sample.sql`에 넣는다. `enabled` 값을 빠뜨리면 서버가 시작되지 않게 `@NotNull Boolean`으로 받는다 | 개발하다가 실제 회원에게 메시지가 가는 것을 막는다. [설정](../adr/0043-config-properties.md) |
| 실제 발송 확인 | 발송 업체를 정하면 `dev`의 `enabled`를 `true`로 바꾸고, `allowed-recipients` 설정에 적은 팀원에게만 알림을 보낸다. `prod`에는 `*`를 적어 모든 회원에게 보낸다. `application.yml`에는 이 설정의 기본값을 두지 않고 `dev`와 `prod`에 따로 적는다. 빠뜨리면 서버가 시작되지 않게 한다 | 알림이 도착하는지, 문구와 링크가 맞는지 회원보다 먼저 확인한다. [ADR](../adr/0067-send-check.md), [발송 업체 비교](../adr/0066-notification-channel.md) |
| 테스트 | `MockRestServiceServer`로 우리가 보낸 요청, 성공 응답, 실패 응답을 하나씩 확인한다 | 다른 테스트는 Client를 가짜로 바꾸므로 업체와 주고받는 형식은 여기서만 확인된다. [ADR](../adr/0036-api-test.md) |

### 이미지 올리기

공개하기 전에는 사람이 이미지 주소를 직접 넣는다. 업로드 API는 관리자 페이지를 만들 때 추가한다.

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 공개하기 전 | `/admin` API의 `imageUrl`이나 `logoUrl`에 `https://` 주소를 넣는다. 이미지 파일을 받았으면 AWS 계정이 있는 서버 개발자가 S3의 `images/`에 올리고 CloudFront(AWS의 이미지 전송 서비스) 주소를 넣는다. 학원 홈페이지처럼 주소가 바뀌지 않는 곳에 이미 있는 이미지는 그 주소를 그대로 넣어도 된다. 인스타그램의 이미지 주소는 넣지 않고 파일로 받아 S3에 올린다. 어느 쪽이든 학원이 사용을 허락한 이미지만 쓴다. S3에 올리는 파일은 2MB 이하의 JPEG, PNG, WebP로, 긴 변은 1,600px 이하로 줄여서 올린다. 파일 이름은 다른 이미지와 겹치지 않게 짓는다 | 파일로 받은 이미지와 이미 주소가 있는 이미지를 모두 넣을 수 있다. 인스타그램의 이미지 주소는 시간이 지나면 만료되어 이미지가 깨진다. 업로드 API와 서버의 S3 권한을 공개 전에 만들지 않아도 된다. [ADR](../adr/0065-image-upload.md) |
| 관리자 페이지에서 올릴 때 | 관리자 페이지가 이미지 파일을 `POST /admin/images`에 multipart로 보내면, 서버가 파일을 S3에 저장하고 이미지 주소를 `{ "url" }`로 응답한다. 관리자 페이지는 이 주소를 수업, 학원, 배너를 저장하는 요청의 `imageUrl`이나 `logoUrl`에 넣는다. 회원의 화면은 CloudFront의 주소로 이미지를 보여 준다 | EC2를 다시 만들어도 이미지가 남고, 이미지를 보내는 요금이 거의 들지 않는다. [ADR](../adr/0065-image-upload.md) |
| 업로드 API가 받는 파일 | 서버는 2MB 이하의 JPEG, PNG, WebP만 받고, 파일의 첫 바이트로 종류를 확인한다. 저장할 이름은 `images/{UUID}.{확장자}`로 새로 만든다. 관리자 페이지는 파일을 보내기 전에 이미지의 긴 변을 1,600px 이하로 줄인다 | 확장자만 바꾼 파일을 막고, 회원이 큰 이미지를 내려받느라 기다리지 않게 한다. [ADR](../adr/0065-image-upload.md) |

### 후속 작업

요청을 처리할 때는 할 일을 DB에 저장만 하고, `Job`이 저장된 일을 꺼내 처리한다.

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 할 일 저장 | 원인이 된 데이터와 같은 트랜잭션에서 저장하고, 받을 사람마다 한 행씩 만든다. 예: `AdminLessonService.updateLesson`이 `NotificationService`를 호출해 저장한다. 컬럼은 `status`, `attemptCount`, `attemptedAt`을 둔다. 보낼 내용은 저장하지 않고 발송할 때 만든다. 회원이 받은 알림을 화면에서 다시 보여 줘야 할 때만, 발송에 성공한 뒤 보낸 글을 저장한다 | 휴강만 저장되고 알림이 빠지는 일이 없다. 누구에게 보내지 못했는지 알 수 있다. [ADR](../adr/0009-db-and-job.md) |
| `Job` | 그 도메인의 `service` 패키지에 `{하는 일}Job` 클래스를 만들고 `@Scheduled(fixedDelay = …)` 메서드를 둔다. `@Transactional`은 붙이지 않는다. `loop.scheduling` 설정으로 모든 `Job`을 한 번에 켜고 끄며, 기본값은 켜짐이고 테스트에서는 끈다. 이 설정은 `Job`을 처음 만드는 PR에서 추가한다 | 요청 없이 실행되는 코드를 이름으로 찾는다. [ADR](../adr/0009-db-and-job.md) |
| 하나를 처리하는 순서 | ① 행을 잠그고 시도한 횟수와 시각을 저장한다 ② 외부 API를 호출한다 ③ 결과를 저장한다. 세 단계는 각각 다른 트랜잭션이다 | 처리하다 서버가 꺼져도 시도한 기록이 남고, 서버가 두 대여도 같은 일은 한 대만 처리한다. [ADR](../adr/0041-job-steps.md) |
| 결과에 따른 상태 | 처음은 `PENDING`, 성공하면 `SENT`, 보낼 필요가 없어졌거나 `enabled`가 꺼져 있으면 `SKIPPED`다. 실패했거나 보냈는지 알 수 없으면 1분 뒤 한 번만 다시 시도하고, 또 실패하면 `FAILED`로 바꾸고 `error` 로그를 남긴다. 로그의 문구는 `알림 발송`으로 시작한다 | `PENDING`으로 계속 남는 일이 없다. [디스코드 알림](monitoring.md)은 로그에서 이 문구를 찾아 디스코드로 알린다. [ADR](../adr/0041-job-steps.md) |
| 두 번 보내지 않게 할 때 | 업체가 중복 방지 키(같은 키로 다시 요청하면 한 번만 처리하는 값)를 지원하면 우리 알림의 ID를 키로 함께 보낸다. Client 테스트에서 요청에 이 키가 있는지 확인한다 | 응답을 받지 못해 다시 보내도 회원은 알림을 한 번만 받는다. [ADR](../adr/0041-job-steps.md) |
| 하나가 실패했을 때 | 예외를 잡고 다음 할 일을 계속 처리한다 | 한 명의 실패로 나머지 회원이 알림을 못 받는 것을 막는다. [ADR](../adr/0041-job-steps.md) |
| 테스트 | `Job`을 직접 호출해 정상 처리, 하나가 실패해도 나머지는 처리됨, 두 번 실패하면 `FAILED`, 보낼 필요가 없으면 `SKIPPED`, 동시에 두 번 실행해도 한 번만 발송됨을 확인한다 | 버그가 생기기 쉬운 다섯 가지다 |

## 예시

알림을 발송하는 `Job`이다. 알림 기능은 아직 기본 프로젝트에 없고 발송 업체도 정해지지 않아, Client의 이름과 실행 간격은 구현할 때 달라질 수 있다.

```java
// domain/notification/service/NotificationJob.java
@Scheduled(fixedDelay = 10, timeUnit = TimeUnit.SECONDS)
public void sendNotifications() {
    for (Long id : notificationService.getPendingIds()) {
        try {
            sendNotification(id);
        } catch (RuntimeException e) { // DB 오류 등. PENDING으로 남아 1분 뒤 다시 시도한다
            log.atWarn().addKeyValue("notificationId", id).setCause(e).log("알림 발송 처리 실패");
        }
    }
}

private void sendNotification(Long id) {
    if (!notificationService.startSending(id)) {
        return;
    }
    Optional<NotificationMessage> message = notificationService.getMessage(id);
    if (message.isEmpty()) { // 보낼 필요가 없어졌다
        notificationService.skipSending(id);
        return;
    }
    Optional<String> messageId;
    try {
        messageId = notificationClient.send(message.get());
    } catch (BusinessException e) { // Client가 바꿔 던진 발송 실패
        notificationService.failSending(id, e); // 마지막 시도였으면 FAILED와 error, 아니면 warn
        return;
    }
    messageId.ifPresentOrElse(
            sentId -> notificationService.completeSending(id, sentId), // 보낸 글도 저장하면 message를 함께 넘긴다
            () -> notificationService.skipSending(id)); // enabled가 꺼져 있다
}

// domain/notification/service/NotificationService.java. @Transactional은 클래스에 붙어 있다
/** 시도한 기록을 먼저 저장한다. false면 이번에는 보내지 않는다. */
public boolean startSending(Long id) {
    LocalDateTime now = LocalDateTime.now(clock);
    Notification notification = notificationRepository.findByIdForUpdate(id).orElse(null); // 행을 잠그고 조회한다
    // 회원이 탈퇴해 알림이 지워졌거나, 다른 서버가 이미 처리했거나, 시도한 지 1분이 안 됐다
    if (notification == null || !notification.isPending() || !notification.isDue(now)) {
        return false;
    }
    if (notification.hasNoAttemptLeft()) { // 마지막 시도 도중에 서버가 꺼졌다
        notification.fail();
        log.atError().addKeyValue("notificationId", id).log("알림 발송 결과를 알 수 없음");
        return false;
    }
    notification.startAttempt(now);
    return true;
}
```

## 아직 정하지 않은 것

| 항목 | 정할 때 |
| --- | --- |
| 회원에게 알림을 보낼 방법. 서버 팀은 1/15에는 알림 없이 공개하고, 그 뒤에 알림톡을 붙이자고 제안한다([ADR](../adr/0066-notification-channel.md)). 기획에서 정하기 전에는 수업이 바뀐 기록만 `lesson_changes`에 남긴다. 알림 테이블과 `Job`은 만들지 않는다. 바뀐 내용을 묶어 보내기로 정해지면 저장하는 모양부터 달라지기 때문이다 | 기획에서 알림을 보내는 방법을 정할 때. 번호가 없거나 수신을 거부한 회원을 `SKIPPED`로 둘지도 함께 정한다 |
| 보냈는지 알 수 없는 알림을 다시 보낼지. 지금은 회원이 휴강을 모르고 학원에 가는 것보다 알림을 두 번 받는 것이 낫다고 보고 서버가 한 번 더 보낸다 | 기획에서 발송 실패의 처리 방법을 정할 때. 두 번 가면 안 된다고 정하면 [ADR](../adr/0041-job-steps.md)의 방법으로 바꾼다 |
| 서버가 S3에 이미지를 올릴 권한을 받는 방법 | 관리자 페이지에 업로드 기능을 추가할 때. 후보는 [ADR](../adr/0065-image-upload.md)에 있다 |
| 강사가 사진 사용 동의를 철회하면 S3의 이미지 파일까지 지울지 | 기획에서 사진 사용 동의를 받는 방법을 정할 때 |
