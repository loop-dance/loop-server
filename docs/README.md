# 서버 개발 문서

서버를 개발할 때 따르는 규칙과 그 이유를 둔다. 여기가 원본이다. 노션에도 같은 본문이 있지만 `loop-decision` 스킬이 여기에 맞춰 고치므로, 노션에서 직접 고치지 않는다.

| 폴더 | 답하는 질문 | 바뀔 때 |
| --- | --- | --- |
| `standards/` | 지금 무엇을 따라야 하나? | 그 자리에서 고친다. 늘 현재 규칙만 있다 |
| `adr/` | 왜 그렇게 정했나? | 새 ADR을 쓰고 이전 파일은 지운다. 이전 내용은 Git 기록에서 본다 |
| `learning/` | 어떻게 동작하나? | 틀린 곳을 고친다 |

## 무엇을 어디에 쓰나

문장마다 위에서부터 묻고, 처음 "예"가 나온 곳에만 쓴다. 다른 문서에서도 필요하면 옮겨 적지 않고 링크한다.

| 질문 | 쓰는 곳 | 고치는 사람 |
| --- | --- | --- |
| 기획 용어를 코드에서 부르는 이름인가? | [용어표](terms.md) | 서버 |
| 앞으로 만들 다른 기능도 똑같이 따를 개발 방법인가? | `standards/` | 서버 |
| 특정 테이블의 컬럼이나 제약인가? | [ERDCloud의 ERD](https://www.erdcloud.com/d/KnS6B4L3vDL2J2m7T)(팀원만 볼 수 있다) | 서버 |
| 서버가 없어도 정할 수 있는, 사용자가 보거나 겪는 것인가? 예: 문구, 기간, 보여 주는 순서 | 노션의 기능명세서 | 기획 |
| 그 API를 부르는 웹 개발자가 알아야 하나? 예: 주고받는 값, 오류, 실패했을 때 웹이 할 일 | 노션의 API 명세 | 서버 |
| 그 기능을 만드는 서버 개발자만 알면 되나? 예: 카카오가 준 오류를 처리하는 방법 | 이슈의 완료 조건. 만든 뒤에는 코드와 테스트 | 서버 |

- 서버는 고치는 사람이 서버인 문서만 고친다. 기능명세서, PRD, 화면설계서처럼 기획과 디자인이 쓰는 문서는 읽기만 하고, 틀리거나 빠진 것은 그 파트에 알린다.
- 나중에 바꾸기 어려운 선택은 이유를 `adr/`에 쓴다. 기능 하나에만 해당하는 선택이면 표준에는 고른 방법 한 줄과 ADR 링크만 둔다.
- 표준에 나오는 수업이나 찜은 코드의 모양을 보여 주는 예시이므로, 기능은 명세를 보고 만든다. ADR에서 고른 것은 예시가 아니라 따를 결정이다.
- 표준과 코드가 다르면 어느 쪽이 맞는지 정하고 같은 PR에서 맞춘다.

## 문서를 바꿀 때

- 규칙을 바꾸는 코드와 문서는 같은 PR에 넣는다. 기본 브랜치에 있는 규칙을 따른다. 팀이 이야기해 정했는지는 노션 문서의 `상태`에서 본다.
- 나중에 바꾸면 쌓인 데이터나 이력, API, 다른 파트의 코드, 배포 방식까지 바꿔야 하는 선택을 후보와 비교해 정했으면 ADR을 쓴다. 나머지는 표준만 고친다.
- ADR이 있는 결정을 바꾸면 다음 번호로 새 ADR을 쓴다. `배경`에 이전 결정과 바꾸는 이유를 적고 비교표에 이전 안을 넣은 뒤, 이전 ADR 파일을 지운다. 표준의 이유 링크와 `docs/`의 다른 문서에 적힌 이전 값도 함께 고친다. 여러 선택을 묶은 ADR에서 하나만 바뀌면 그 선택만 지운다.
- 형식은 같은 폴더의 문서를 따른다.
- 파일 이름은 영문 소문자와 하이픈으로 짓는다. ADR은 `0008-image-upload.md`처럼 네 자리 번호를 붙인다. 다른 PR과 번호가 겹치면 나중에 합치는 쪽이 번호와 링크를 바꾼다. 합쳐진 뒤에는 이름을 바꾸지 않는다.
- 표준과 ADR의 맨 위에는 `date`를 적는다. `notion`은 노션의 같은 문서 주소이고, 스킬이 노션을 맞출 때 쓴다.

올리기 전에 목록을 다시 쓰고 검사한다.

```sh
node .agents/skills/loop-decision/scripts/docs.mjs index
node .agents/skills/loop-decision/scripts/docs.mjs check
```

기본 브랜치에 합쳐지면 AI에게 "노션 맞춰 줘"라고 한다.

## 목록

<!-- 목록 시작: docs.mjs index가 쓴다 -->

### 개발 표준

- [API 응답 형식](standards/api.md)
- [자동 검사 도구](standards/checks.md)
- [외부 API와 후속 작업](standards/external.md)
- [GitHub 협업](standards/github.md)
- [엔티티와 조회](standards/jpa.md)
- [로그 작성과 문제 찾기](standards/logging.md)
- [로그인](standards/login.md)
- [모니터링과 장애 대응](standards/monitoring.md)
- [네이밍 규칙](standards/naming.md)
- [Spring 프로젝트 설정](standards/setup.md)
- [Spring 코드 작성](standards/spring.md)
- [테스트와 자동 검사](standards/test.md)

### ADR

- 0001 [도메인별 패키지 안에서 계층을 나눈다](adr/0001-domain-folders.md)
- 0002 [시각은 모두 한국 시각으로 저장한다](adr/0002-korean-time.md)
- 0003 [테스트는 실제 PostgreSQL로 실행한다](adr/0003-real-postgresql-tests.md)
- 0004 [테스트 도구는 Spring Boot 기본 도구를 사용한다](adr/0004-test-tools.md)
- 0005 [CloudWatch와 Sentry로 장애를 감지한다](adr/0005-cloudwatch-and-sentry.md)
- 0006 [응답은 status, code, message, data로 감싼다](adr/0006-wrapped-response.md)
- 0007 [로그인은 JWT 쿠키 하나로 유지한다](adr/0007-login-jwt-cookie.md)
- 0008 [업무 용어는 용어표의 영문 이름으로 통일한다](adr/0008-shared-glossary.md)
- 0009 [후속 작업은 DB에 저장하고 Job이 처리한다](adr/0009-db-and-job.md)
- 0010 [Java 25와 Spring Boot 4.2를 사용한다](adr/0010-java-and-boot-version.md)
- 0011 [테이블 변경은 Flyway의 SQL 파일로 관리한다](adr/0011-flyway.md)
- 0012 [동적 조회 조건은 QueryDSL로 작성한다](adr/0012-querydsl.md)
- 0013 [권한은 URL로 나누고 소유자는 조회 조건으로 확인한다](adr/0013-access-by-url.md)
- 0014 [예외 클래스는 하나만 두고 오류 코드로 나눈다](adr/0014-business-exception.md)
- 0015 [의존성은 생성자로 주입받는다](adr/0015-constructor-injection.md)
- 0016 [다른 도메인은 조회만 직접 하고 변경은 맡긴다](adr/0016-cross-domain.md)
- 0017 [업무 규칙은 엔티티에 둔다](adr/0017-entity-rules.md)
- 0018 [Lombok은 네 가지만 쓴다](adr/0018-lombok.md)
- 0019 [Service에 인터페이스를 만들지 않는다](adr/0019-no-service-interface.md)
- 0020 [값이 없을 수 있으면 @Nullable로 표시한다](adr/0020-nullable.md)
- 0021 [요청과 응답은 엔티티 대신 record로 주고받는다](adr/0021-record-dto.md)
- 0022 [Service는 하는 일이 다를 때 나눈다](adr/0022-split-service.md)
- 0023 [Service 클래스에 @Transactional을 붙인다](adr/0023-transaction.md)
- 0024 [형식은 DTO, 업무 조건은 엔티티와 Service에서 검증한다](adr/0024-validation.md)
- 0025 [이름은 값의 종류가 보이게 짓는다](adr/0025-name-form.md)
- 0026 [수업 종료 여부는 저장하지 않고 계산한다](adr/0026-computed-status.md)
- 0027 [동시에 수정하면 나중에 저장한 쪽을 거절한다](adr/0027-concurrency.md)
- 0028 [삭제한 뒤에도 보여 줄 데이터만 남기고 나머지는 지운다](adr/0028-delete.md)
- 0029 [엔티티는 create로 만들고 setter를 두지 않는다](adr/0029-entity-create.md)
- 0030 [정해진 종류는 enum을 문자열로 저장한다](adr/0030-enum-string.md)
- 0031 [기본 키는 DB가 만드는 숫자로 한다](adr/0031-identity-key.md)
- 0032 [DB는 JPA로 다룬다](adr/0032-jpa.md)
- 0033 [연관관계는 @ManyToOne 단방향만 쓴다](adr/0033-many-to-one.md)
- 0034 [연관 데이터는 Service 안에서 모두 조회한다](adr/0034-n-plus-one.md)
- 0035 [이름 검색은 LIKE로 한다](adr/0035-search-like.md)
- 0036 [테스트는 API 테스트를 중심으로 작성한다](adr/0036-api-test.md)
- 0037 [테스트 이름은 한글 메서드로 쓴다](adr/0037-korean-test-name.md)
- 0038 [놓치기 쉬운 실수만 ArchUnit으로 검사한다](adr/0038-archunit.md)
- 0039 [포맷은 Spotless, 실수는 Error Prone으로 검사한다](adr/0039-format-and-errorprone.md)
- 0040 [요청마다 로그 한 줄을 JSON으로 남긴다](adr/0040-request-log.md)
- 0041 [시도한 기록을 먼저 저장하고 한 번만 재시도한다](adr/0041-job-steps.md)
- 0042 [외부 API는 RestClient로 호출하고 재시도하지 않는다](adr/0042-rest-client.md)
- 0043 [설정값은 @ConfigurationProperties로 받는다](adr/0043-config-properties.md)
- 0044 [데이터는 PostgreSQL 하나에만 저장한다](adr/0044-postgresql-only.md)
- 0045 [요청 처리는 Spring MVC로 한다](adr/0045-spring-mvc.md)
- 0046 [목록은 페이지 번호로 나눠 조회한다](adr/0046-offset-page.md)
- 0047 [수정은 PUT으로 전체 값을 보낸다](adr/0047-put-only.md)
- 0048 [오류는 상태 코드와 code로 구분한다](adr/0048-status-and-code.md)
- 0049 [Swagger는 코드에서 자동으로 만든다](adr/0049-swagger.md)
- 0050 [URL은 자원 이름으로 짓고 버전을 붙이지 않는다](adr/0050-url.md)
- 0051 [로그인 정보는 HttpOnly 쿠키로 주고받는다](adr/0051-cookie-and-csrf.md)
- 0052 [카카오 인가 코드는 웹이 받아 서버로 보낸다](adr/0052-kakao-code.md)
- 0053 [약관에 동의하기 전에는 회원을 저장하지 않는다](adr/0053-signup-cookie.md)
- 0054 [탈퇴하면 카카오 연결부터 해제한다](adr/0054-withdraw-order.md)
- 0055 [브랜치와 커밋 이름 앞에 작업의 종류를 붙인다](adr/0055-branch-and-commit-names.md)
- 0056 [작업은 GitHub 이슈로만 관리한다](adr/0056-issues-only.md)
- 0057 [PR은 승인 없이 검사만 통과하면 합친다](adr/0057-merge-without-approval.md)
- 0058 [제약은 DB에도 만든다](adr/0058-db-constraints.md)
- 0059 [요청의 문자열은 공통 코드가 먼저 다듬는다](adr/0059-request-text.md)
- 0061 [쿠키의 JWT는 직접 만든 필터로 확인한다](adr/0061-login-filter.md)
- 0062 [공개하기 전에는 부하 테스트를 하지 않는다](adr/0062-load-test.md)
- 0063 [`@Nullable`인 값을 확인하지 않으면 NullAway로 컴파일을 막는다](adr/0063-nullaway.md)
- 0064 [디스크는 CloudWatch Agent로, 인증서는 GitHub Actions로 확인한다](adr/0064-disk-and-cert.md)
- 0065 [이미지는 서버가 받아 S3에 올리고 CloudFront로 보여 준다](adr/0065-image-upload.md)
- 0067 [실제 발송은 dev에서 팀원에게만 보내 확인한다](adr/0067-send-check.md)
- 0068 [수업은 `/admin` API로만 입력하고 관리자 페이지는 나중에 만든다](adr/0068-admin-page.md)
- 0069 [Action은 잠그고, 취약점 검사는 GitHub 기본 설정으로 켠다](adr/0069-github-security.md)
- 0070 [검색 조건의 항목은 서버가 골라서 준다](adr/0070-filter-options.md)
- 0071 [수업에는 바로 전 값만 남긴다](adr/0071-lesson-previous-values.md)
- 0072 [댄서가 연 수업은 수업에 연 댄서를 적는다](adr/0072-lesson-host.md)

<!-- 목록 끝 -->
