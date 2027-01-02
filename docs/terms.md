---
date: 2027-01-02
notion: https://app.notion.com/p/446f4224351181b88312e483cfebbb60
---

# 용어표

기획 용어를 코드, DB, API에서 어떤 이름으로 쓰는지 정리한 표다. 뜻에는 비슷한 이름을 구분하는 데 필요한 것만 적고, 어떻게 동작하는지는 기능명세서에서 본다. 이름의 형식은 [네이밍 규칙](standards/naming.md)을 따른다.

## 결정

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 새 용어가 필요할 때 | 코드를 작성하기 전에 이 표의 관련 있는 용어 아래에 추가한다. 여러 코드나 API에서 함께 쓰는 기획 용어만 넣고, 화면에만 있는 말과 코드 한 곳에서만 쓰는 이름은 넣지 않는다 | 같은 용어를 다른 이름으로 쓰지 않는다. [ADR](adr/0008-shared-glossary.md) |
| 기획에서 뜻이 바뀌었을 때 | 이 표의 뜻과 코드를 함께 고친다 | 이전 뜻을 보고 코드를 작성하는 것을 막는다 |

## 도메인

이 이름으로 도메인 패키지를 만든다. 단, 곡 찜은 별도의 패키지를 만들지 않고 `wish`에 함께 둔다.

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 수업(한 회차) | `lesson` | 같은 수업이라도 날짜와 시각이 다르면 따로 등록한다 |
| 곡 | `song` | |
| 댄서(강사) | `dancer` | 기획서의 '강사'와 '댄서'를 모두 `dancer`로 쓴다 |
| 학원, 장소 | `studio` | 수업이 열리는 곳. 기획서의 '장소 이름'처럼 학원이 아닌 연습실도 `studio`로 쓴다 |
| 지역 | `region` | 구 하나. 시·도는 `sido`에 적는다 |
| 장르 | `genre` | |
| 쿠폰 | `coupon` | |
| 배너 | `banner` | |
| 회원 | `member` | |
| 로그인, 회원가입 | `auth` | 회원 정보 조회와 회원 탈퇴 코드는 `member` 패키지에 둔다 |
| 찜(수업) | `wish` | |
| 찜(곡) | `songWish` | |
| 알림 | `notification` | |

## 수업의 상태

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 신청 가능 | `open` | 종료, 휴강, 마감 중 어느 것도 아닌 수업 |
| 삭제 | `deleted` | 행을 지우지 않고 감춘 수업(`deletedAt`). 수업의 `status` 값으로는 쓰지 않는다. 열리지 않게 된 수업은 삭제가 아니라 휴강이다 |
| 종료 | `ended` | 시작 시각이 된 수업. 진행 중인 수업도 종료다. 끝나는 시각(`endsAt`)과는 관계없다 |
| 휴강 | `canceled` | |
| 마감 | `closed` | 수업의 인원이 모두 찬 것 |
| 대강 | `substituted` | 강사가 바뀐 수업 |
| 시간 변경 | `rescheduled` | 날짜만 바뀐 수업도 시간 변경이다 |
| 이전 강사 | `previousDancerNames` | 대강으로 바뀌기 전의 댄서 이름 |
| 이전 시간 | `previousStartsAt`, `previousEndsAt` | |
| 이전 장소 | `previousStudioName` | 장소가 바뀌기 전의 학원 이름 |

## 수업의 정보

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 수업 제목 | `title` | 운영자가 수업마다 입력한 제목. 수업에서 배우는 곡의 제목(`song`의 `title`)과 다르다 |
| 연 댄서 | `hostDancer` | 수업을 직접 연 댄서. 비어 있으면 학원이 연 수업이다. 수업을 하는 댄서(`dancers`)와 다를 수 있다 |
| 시작 시각, 끝나는 시각 | `startsAt`, `endsAt` | |
| 정보 확인 시각 | `checkedAt` | 운영자가 수업의 공지를 확인한 시각. 데이터를 수정한 시각(`updatedAt`)이 아니다 |
| 난이도 | `difficulty` | 1부터 5까지의 숫자. 화면의 Lv.1부터 Lv.5까지와 같다 |
| 가격(수강료) | `price` | |
| 신청 주소 | `applyUrl` | 신청 페이지 URL. 수업이 열리는 위치가 아니다 |
| 신청 방법 | `applyType` | 온라인 신청(`ONLINE`), 현장 접수만(`ONSITE`). 둘 다 받으면 `ONLINE`이다 |
| 현장 접수 방법, 시간, 결제 방법 | `onsiteMethod`, `onsiteTime`, `onsitePayment` | |
| 시트 클래스 ID | `sheetCode` | 구글 시트에서 수업을 구분하는 값 |
| 환불 규정 | `refundPolicy` | |
| 수업 사진 | `imageUrl` | 학원 로고(`logoUrl`)와 다르다 |
| 상위 장르, 세부 장르 | `parent`, `children` | |

## 곡, 댄서, 학원

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 이름 | `name` | 댄서의 활동명이나 학원의 이름 |
| 곡 제목 | `title` | |
| 가수 | `artist` | 춤을 추는 댄서(`dancer`)와 다르다 |
| 검색용 다른 표기 | `searchAlias` | 화면에는 나오지 않고 검색에만 쓰는 이름. 화면의 이름이 영문이면 한글 표기를, 한글이면 영문 표기를 적는다. 예: 화면의 `NewJeans`를 `뉴진스`로도 찾게 한다 |
| 학원 주소 | `address` | 학원의 위치 |
| 학원 로고 | `logoUrl` | |
| 인스타그램 | `instagramUrl` | |
| 마감 확인 가능 | `closedCheckable` | 마감됐는지 LOOP이 확인할 수 있는 학원인지 |

## 쿠폰

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 할인 방식 | `discountType` | 금액 할인(`AMOUNT`), 비율 할인(`PERCENT`) |
| 할인 값 | `discountValue` | `AMOUNT`면 원, `PERCENT`면 % |
| 쿠폰을 쓴 가격 | `discountedPrice` | 수강료(`price`)에서 쿠폰의 할인을 뺀 금액(원) |
| 쓰는 방법 | `usageGuide` | |
| 쿠폰 받기 주소 | `couponUrl` | |
| 받을 수 있는 마지막 날 | `issueEndDate` | 쿠폰을 쓸 수 있는 마지막 날이 아니다 |
| 소진 | `soldOut` | 수량이 모두 나간 쿠폰 |

## 배너

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 배너의 종류 | `COUPON`, `AD` | 쿠폰 배너와 광고 배너 |
| 배너 이미지 | `imageUrl` | |
| 광고 주소 | `linkUrl` | |

## 검색과 목록

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 검색어 | `keyword` | |
| 시간대 | `timeFrom`, `timeTo` | 수업을 찾을 시각의 범위. 날짜 없이 `19:00`, `21:30`처럼 쓴다. 수업의 시작 시각, 끝나는 시각(`startsAt`, `endsAt`)과 다르다 |
| 정렬 | `sort` | 빠른 일정순(`EARLIEST`), 낮은 가격순(`LOWEST_PRICE`) |
| 표시 순서 | `displayOrder` | 운영자가 정한 순서. 장르와 지역에 쓴다 |
| 신청 가능한 수업만 | `openOnly` | |
| 전체 개수 | `totalCount` | |
| 찜 여부 | `wished` | |

## 회원

| 기획 | 코드 | 뜻 |
| --- | --- | --- |
| 운영자 | `admin` | |
| 가입 | `signup` | |
| 탈퇴 | `withdraw` | |
| 닉네임 | `nickname` | |
| 프로필 사진 | `profileImageUrl` | |
| 카카오 회원번호 | `kakaoId` | |
| 역할 | `role` | |
| 약관 동의 시각 | `termsAgreedAt` | |
