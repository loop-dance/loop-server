---
date: 2027-01-01
notion: https://app.notion.com/p/445f4224351181c79244c2bb23974a80
---

# 테스트는 실제 PostgreSQL로 실행한다

## 배경

API 테스트는 API에 요청을 보내고 응답과 DB에 저장된 값을 검증한다. 이때 사용할 DB와, 앞선 테스트에서 저장한 데이터가 다음 테스트에 영향을 주지 않게 하는 방법을 정해야 했다. 모든 API 테스트가 이 환경에서 실행되므로, 나중에 바꾸면 전체 테스트를 다시 확인해야 한다.

판단 기준: 일부러 넣은 버그를 잡아내는지, 실행 시간, 개발자마다 따로 준비해야 할 것

## 결정

Testcontainers(테스트할 때 DB를 Docker로 실행해 주는 도구)로 PostgreSQL 18을 사용하고, 테스트마다 테이블을 초기화한다. H2(메모리에서 실행되는 DB)는 PostgreSQL 호환 모드를 켜도 생성 컬럼(다른 컬럼으로 자동 계산되는 컬럼)이 있는 우리 테이블을 만들지 못했다. 트랜잭션을 롤백하는 방식은 데이터가 저장되지 않는 버그를 넣어도 테스트가 그대로 통과했다. H2와 롤백이 더 가볍지만 실제 DB를 써도 DB를 시작하는 데 1초쯤 걸리고, 테이블 초기화는 모든 테스트를 합쳐도 1초가 걸리지 않는다. 그래서 테스트를 가볍게 하려고 버그를 놓칠 이유가 없다.

## 후보 비교

### 테스트에 사용할 DB

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **Testcontainers의 PostgreSQL** (선택) | 운영 DB와 동일하게 동작한다. 테스트할 때 자동으로 실행되고 종료된다 | Docker가 실행 중이어야 한다. 처음 한 번은 이미지를 내려받는 시간이 필요하다 |
| H2 (메모리에서 실행되는 DB) | Docker가 필요 없다 | 생성 컬럼의 문법이 달라 곡과 댄서 테이블을 만들지 못한다 |
| 공용 개발 DB | 따로 준비할 것이 없다 | 개발자 세 명의 데이터가 섞여, 다른 사람이 넣은 데이터 때문에 내 테스트가 실패할 수 있다 |

### 테스트 간 데이터 격리

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **테스트마다 테이블 초기화** (선택) | 일부러 넣은 '데이터가 저장되지 않는 버그'를 잡아냈다 | 초기화 한 번에 5ms 정도 걸린다 |
| 테스트에 `@Transactional`을 붙여 롤백 | 초기화 시간이 들지 않는다 | 버그가 있을 때와 없을 때의 테스트 결과가 같았다. 삭제 SQL 실행이나 `version` 컬럼(동시 수정을 감지하는 값) 증가처럼 실제로 커밋될 때 일어나는 동작을 확인할 수 없다 |
| 테스트마다 Spring을 새로 시작 | 데이터가 섞일 가능성이 없다 | 테스트마다 서버를 시작하는 시간이 추가된다 |

## 트레이드오프

- 더 많은 버그를 잡는 대신 Docker가 실행 중이어야 한다. 로컬 개발용 DB도 Docker로 실행하므로 새로 설치할 것은 없다.
- 운영과 같은 DB로 검증하는 대신 DB를 시작하고 초기화하는 시간이 든다. PostgreSQL과 Spring을 한 번만 시작해 모든 테스트가 공유한다. 기본 프로젝트의 전체 검사를 처음부터 실행하는 데, 다른 작업을 하지 않는 PC에서 30초 정도 걸렸다.

## 다시 볼 때

- `./gradlew check` 실행 시간 때문에 PR 처리가 늦어질 때 (테스트를 나눠 병렬로 실행하는 방법을 검토한다)

## 참고

- [Spring Boot: Testcontainers](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)
- [Spring: 롤백 방식이 놓치는 오류](https://docs.spring.io/spring-framework/reference/testing/testcontext-framework/tx.html#testcontext-tx-false-positives)
- [H2: PostgreSQL 호환 모드](https://www.h2database.com/html/features.html), [H2가 지원하는 인덱스](https://www.h2database.com/html/commands.html)
