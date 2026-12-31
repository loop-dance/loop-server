---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181b4b5f5f4f329bb68af
---

# `@Nullable`인 값을 확인하지 않으면 NullAway로 컴파일을 막는다

## 배경

[값이 없을 수 있으면 `@Nullable`을 붙이기로](0020-nullable.md) 했지만, `@Nullable`인 값을 확인하지 않고 써도 컴파일은 성공한다. 곡이 없는 수업에서 `lesson.getSong().getTitleKo()`를 호출하면 그 요청이 500으로 응답한다. NullAway(`@Nullable`인 값을 확인하지 않고 쓰는 코드를 컴파일할 때 막는 도구)는 이미 쓰고 있는 Error Prone에 추가하는 검사다. 이 검사를 켤지, 켠다면 어느 코드에 켤지 정해야 했다.

판단 기준: 잘못된 코드를 실제로 막는지, 올바른 코드를 얼마나 막는지, 고칠 코드의 양, 컴파일 시간

## 결정

NullAway를 `src/main`에만 오류로 켠다. 기본 프로젝트에 켜 보니 일부러 틀리게 작성한 코드 13가지 가운데 11가지를 컴파일에서 막았고, 컴파일은 0.3초 늘었다. 코드는 대부분 AI가 작성하고 PR은 승인 없이 합치므로, 사람이 놓친 `null`을 컴파일러가 막아 주는 이점이 크다.

기본 프로젝트에서 나온 오류 10개 가운데 실제 버그는 없었다. 그래도 켜는 것은 앞으로 작성할 코드를 막기 위해서다. 기능 코드가 늘어난 뒤에 켜면 고칠 곳도 늘어나므로 기본 프로젝트를 저장소에 올리기 전에 켠다.

NullAway의 공식 문서는 Lombok과 함께 쓰는 것을 특별히 권하지 않는다. Lombok이 컴파일 도중에 코드를 바꾸기 때문이다. 우리가 허용한 Lombok 어노테이션 네 가지에서는 잘못된 오류가 나지 않았고, `@Getter`가 만든 메서드가 `@Nullable` 필드를 반환하는 것도 알아봤다.

테스트 코드에는 켜지 않는다. 오류가 29개 나왔지만 실제 버그는 없었다. 테스트에서 `null`을 잘못 쓰면 그 테스트가 바로 실패하므로 컴파일에서 한 번 더 막을 필요가 없다.

### 실험 결과

기본 프로젝트(`src/main` 122개 파일, `src/test` 33개 파일)에서 NullAway 0.14.4, Error Prone 2.54.0, Java 25로 확인했다.

| 확인한 것 | 결과 |
| --- | --- |
| `src/main`의 오류 | 10개. 실제 버그 0개. 8개는 Spring의 메서드가 `@Nullable`을 반환하는데 우리 코드에서는 값이 항상 있는 경우다. 나머지는 확인한 결과를 `boolean` 변수에 담은 코드 1개와, 두 이름 중 하나가 있다는 것을 DB 제약이 보장하는 코드 1개다 |
| 고친 양 | Java 파일 7개에서 29줄을 추가하고 15줄을 지웠다. 고친 뒤 `./gradlew check`의 테스트 168개가 모두 통과했다 |
| `src/test`의 오류 | 29개. 실제 버그 0개. 예제 데이터를 만들 때 `null`을 넘기거나, 응답의 쿠키를 확인하지 않고 읽는 코드다 |
| JPA 엔티티 | 오류 0개. `protected` 기본 생성자는 Lombok으로 만들어도, 직접 작성해도 걸리지 않는다 |
| QueryDSL이 만든 Q 클래스 | 오류 15개. 고칠 수 없는 코드이므로 `build/generated` 폴더를 검사에서 뺐다. 뺀 뒤에는 0개다 |
| 막은 코드 | getter, record, `Map.get`의 결과를 확인하지 않고 호출, `Integer`를 `int`로 계산, `null`을 받지 않는 파라미터에 전달(`findById` 포함), `null` 반환, 람다 안에서 확인하지 않고 호출 |
| 막지 못한 코드 | `stream().map(Lesson::getApplyUrl).map(String::trim)`처럼 메서드 참조를 이어 쓴 코드, 엔티티의 `create`에서 필수 필드에 값을 넣지 않은 코드 |
| `compileJava` 시간 | 2.19초에서 2.47초로 늘었다(처음부터 컴파일하는 것을 10번씩 잰 중앙값) |

## 후보 비교

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **NullAway를 `src/main`에만 켠다** (선택) | 확인하지 않은 `null`을 로컬에서 컴파일할 때 바로 안다. 이미 쓰는 Error Prone에 추가하는 것이라 `build.gradle`에 7줄만 더 적는다 | 값이 항상 있는 코드도 가끔 막는다. 오류 메시지가 영어다. Error Prone의 버전을 올릴 때 NullAway가 지원하는지 함께 확인해야 한다 |
| NullAway를 `src/test`에도 켠다 | 테스트 코드도 같은 규칙을 따른다 | 버그가 없는 29곳을 고쳐야 한다. 테스트를 작성할 때마다 `null` 확인을 더 적어야 한다 |
| NullAway의 JSpecify 모드를 켠다 | `List<@Nullable String>`처럼 목록 안의 `null`까지 검사한다 | `src/main`의 오류가 12개로, 실험 기능까지 켜면 19개로 늘어난다. 공식 문서가 아직 개발 중이고 잘못된 오류가 날 수 있다고 밝힌다 |
| NullAway를 쓰지 않고 IDE의 경고만 본다 | 추가할 설정과 고칠 코드가 없다. 올바른 코드를 막지 않는다 | 경고가 있어도 빌드는 성공한다. IDE를 쓰지 않는 AI는 경고를 보지 못한다 |

## 트레이드오프

- 확인하지 않은 `null`을 막는 대신, 값이 항상 있는 코드에도 `Objects.requireNonNull(값)`을 적어야 할 때가 있다. 기본 프로젝트에서는 다섯 곳에 적었다.
- `requireNonNull`은 값이 `null`이면 예외를 던지므로 오류를 없애려고 아무 데나 적으면 그대로 500이 된다. DB 제약이나 앞의 코드가 값을 보장할 때만 `requireNonNull`을 쓰고, 정말 없을 수 있는 값은 `if`로 확인한다.
- NullAway는 `@Nullable`을 믿고 검사한다. 값이 없을 수 있는 필드에 `@Nullable`을 빠뜨리면 NullAway도 막지 못한다.

## 다시 볼 때

- 올바른 코드가 같은 이유로 두 번 이상 막혀 `@SuppressWarnings("NullAway")`를 붙였을 때
- Java나 Error Prone의 버전을 올리는데 NullAway가 지원하지 않을 때. `build.gradle`에서 NullAway만 끄고 올린다

## 참고

- [NullAway: 설치와 Lombok 지원 범위](https://github.com/uber/NullAway/blob/master/README.md)
- [NullAway: 설정](https://github.com/uber/NullAway/wiki/Configuration), [JSpecify 모드](https://github.com/uber/NullAway/wiki/JSpecify-Support)
- [NullAway: 오류 메시지와 고치는 방법](https://github.com/uber/NullAway/wiki/Error-Messages)
- [Spring: Null-safety](https://docs.spring.io/spring-framework/reference/core/null-safety.html)
