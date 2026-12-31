---
date: 2026-12-30
notion: https://app.notion.com/p/446f4224351181f5891cfc645fd2e940
---

# Action은 잠그고, 취약점 검사는 GitHub 기본 설정으로 켠다

## 배경

저장소가 공개되어 있고, GitHub Actions가 코드를 검사하고 AWS에 배포한다. 다른 사람이 만든 Action이나 라이브러리에 악성 코드나 취약점이 있으면 우리 서버도 위험해진다. GitHub가 공개 저장소에 무료로 주는 보안 기능 가운데 무엇을 켤지, Action과 라이브러리의 버전을 어떻게 올릴지 정해야 했다.

판단 기준: 공식 문서가 권하는지, Java 25와 Spring Boot 4.2에서 동작하는지, 사람이 할 일이 얼마나 늘어나는지, 공개 전후(1/10~1/23)에 버전이 바뀌지 않는지

## 결정

- **Action**: `gh actions-lock`으로 `.github/workflows/actions.lock`을 만들어 커밋 SHA를 고정한다. GitHub의 공식 문서가 가장 강한 방법으로 권하고, 명령 하나로 파일이 만들어진다.
- **CodeQL**(코드에서 SQL 삽입 같은 취약점을 찾는 GitHub의 도구): 저장소 설정에서 기본 설정(default setup)으로 켠다. workflow 파일을 만들지 않아도 되고, 직접 빌드하는 방식과 찾은 결과가 같았다.
- **Gradle 라이브러리 목록**: 저장소 설정에서 자동 제출(Automatic dependency submission)을 켠다. 켜지 않으면 Dependabot이 간접 라이브러리(우리가 추가한 라이브러리가 다시 쓰는 라이브러리)의 취약점을 알려 주지 못한다.
- **일반 버전 업데이트**: 1/24부터 한 달에 한 번, Gradle과 Action의 PR을 하나씩만 받는다. 1/23까지는 보안 패치 외에 버전을 올리지 않기로 했으므로 그 전에는 켜지 않는다.

앞의 세 가지는 기본 프로젝트를 저장소에 올린 날 켠다.

## 후보 비교

공식 문서와 버전은 2026-12-30에 확인했다.

### Action의 버전을 고정하는 방법

태그(`@v7`)는 만든 사람이 다른 커밋으로 옮길 수 있다. 만든 사람의 계정이 도용되면 우리가 아무것도 바꾸지 않아도 악성 코드가 실행된다. 배포 workflow는 AWS 권한을 받으므로 특히 위험하다.

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **`actions.lock`으로 고정** (선택) | Action이 안에서 쓰는 다른 Action까지 커밋을 고정한다. workflow에는 `@v7.0.1`처럼 읽을 수 있는 버전이 남는다. Dependabot이 버전을 올릴 때 이 파일도 함께 고친다 | 2026-10-28에 정식 출시되어 자료가 적다. workflow에 Action을 추가한 사람이 `gh actions-lock`을 다시 실행해야 한다. 다른 저장소의 reusable workflow는 고정하지 못한다 |
| workflow에 커밋 SHA를 직접 적는다 | 추가로 설치할 것이 없다. 오래 쓰인 방법이라 자료가 많다 | 어떤 버전인지 읽을 수 없어 주석을 달아야 한다. SHA로 적은 Action에는 Dependabot이 취약점을 알려 주지 않는다. Action이 안에서 쓰는 다른 Action은 고정하지 못한다 |
| 태그로 쓴다. 예: `@v7` | 가장 짧고 버그 수정이 자동으로 들어온다 | 태그가 다른 커밋으로 옮겨져도 알 수 없다. 공식 문서는 만든 사람을 믿을 수 있을 때만 쓰라고 한다 |

기본 프로젝트의 `check.yml`로 확인했다. 명령을 한 번 실행하자 Action 세 개의 커밋이 `actions.lock`에 기록되고, workflow의 `@v7`은 `@v7.0.1`로 바뀌었다. 새 Action을 추가하고 `actions.lock`을 고치지 않으면 `gh actions-lock --verify-local`이 실패했다.

### CodeQL

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **기본 설정으로 켠다** (선택) | 저장소 설정에서 한 번 켜면 끝난다. `develop`과 `main`으로 올린 PR과 합친 커밋, 매주 한 번 자동으로 검사한다. workflow 파일도 검사한다 | 검사하는 방법을 세밀하게 바꿀 수 없다. 우리 상황에서는 문제가 아닌 경고를 사람이 판단해 닫아야 한다 |
| workflow를 직접 만든다 | 빌드 명령, 검사할 시점, 검사 항목을 정할 수 있다 | workflow 파일을 관리하고 CodeQL Action의 버전을 올려야 한다. 우리 코드에서는 찾은 결과가 기본 설정과 같았다 |
| 켜지 않는다 | 판단할 경고가 없다 | 요청값을 이어 붙인 SQL처럼 테스트를 통과하는 취약점을 리뷰에서 찾아야 한다 |

CodeQL은 Java 26까지, Spring MVC와 JPA도 지원한다. CodeQL 2.27.7로 기본 프로젝트를 검사한 결과는 다음과 같다. 내 PC에서 실행했고 GitHub에서는 아직 실행하지 않았다.

- 기본 설정과 같은 방식(빌드하지 않고 분석)으로 Java 파일 155개를 모두 읽었고, 1분 30초쯤 걸렸다.
- 경고는 `SecurityConfig`에서 CSRF 보호를 껐다는 1건이다. [쿠키의 `SameSite=Lax`와 CORS로 막기로 정한 것](0051-cookie-and-csrf.md)이므로 이유를 적고 닫는다.
- 요청값을 이어 붙인 SQL과 JPQL을 일부러 넣자 둘 다 찾았다. 요청으로 받은 주소를 `RestClient`로 호출하는 코드는 찾지 못했다.

### Gradle 라이브러리 목록 제출

GitHub는 `build.gradle`을 읽기만 해서는 Gradle의 간접 라이브러리를 알 수 없다. 기본 프로젝트의 `build.gradle`에는 서버가 실행할 때 쓰는 라이브러리가 15개 적혀 있지만, 실제로는 Tomcat과 Jackson을 포함해 127개가 들어간다. Dependabot의 보안 수정 PR도 Gradle에서는 제출한 목록이 있어야 만들어진다.

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **자동 제출을 켠다** (선택) | 저장소 설정에서 한 번 켜면 끝난다. `develop`의 `build.gradle`이 바뀔 때마다 GitHub가 목록을 만든다 | 서버에 들어가지 않는 테스트와 빌드 도구의 취약점도 알린다 |
| `gradle/actions/dependency-submission` workflow를 만든다 | 테스트용 라이브러리를 목록에서 뺄 수 있다 | workflow를 하나 더 관리하고, 그 workflow에 저장소 쓰기 권한을 줘야 한다 |
| 제출하지 않는다 | 켤 것이 없다. 알림이 가장 적다 | Tomcat이나 Jackson에 취약점이 나와도 알림이 오지 않는다 |

### 일반 버전 업데이트

보안 수정 PR은 취약점이 있을 때 오고, 일반 버전 업데이트는 취약점이 없어도 새 버전이 나오면 PR을 만든다.

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **1/24부터 월 1회, 묶어서 받는다** (선택) | 한 달에 PR이 많아야 두 개다. Spring Boot 4.2의 버그 수정을 놓치지 않는다. 잠근 Action도 함께 올라간다 | 매달 PR을 확인하고 개발 서버에서 동작을 봐야 한다. 묶은 PR의 검사가 실패하면 원인이 된 라이브러리를 찾아야 한다 |
| 켜지 않고 보안 알림만 받는다 | 할 일이 가장 적다 | 간접 라이브러리의 취약점은 PR이 만들어지지 않는다. 그때 밀린 버전을 한꺼번에 올려야 할 수 있다 |
| 지금부터 매주 받는다 | 한 번에 바뀌는 양이 적다 | 공개 준비 기간에 버전을 바꾸는 PR이 쌓인다. 1/10~1/23에는 받아도 합칠 수 없다 |

메이저 버전과 Spring Boot의 마이너 버전(4.2 → 4.3)은 자동으로 받지 않는다. 이 버전은 설정이나 코드를 함께 고쳐야 할 수 있어 사람이 따로 올린다.

## 트레이드오프

- Action의 커밋을 고정하는 대신 Action의 버그 수정이 자동으로 들어오지 않는다. 1/24부터 월 1회 PR로 받는다.
- 취약점을 일찍 아는 대신 알림을 확인할 일이 생긴다. 알림이 온 라이브러리가 서버에 들어가지 않는 테스트나 빌드 도구면 급하게 올리지 않고 월 1회 PR에서 올린다.
- CodeQL 검사는 PR을 합치는 필수 조건으로 두지 않는다. 필수로 두면 잘못된 경고 하나가 모든 사람의 합치기를 막는다. 대신 CodeQL이 끝나기 전에 PR을 합칠 수 있으므로, PR을 올린 사람이 합친 뒤에라도 경고를 확인해 고친다.
- 간접 라이브러리의 취약점은 Dependabot이 알려 주기만 한다. Tomcat이나 Jackson이면 사람이 Spring Boot를 최신 4.2.x로 올린다.

## 다시 볼 때

- Action이나 workflow를 바꾸지 않았는데 `actions.lock` 때문에 배포가 막혔을 때. 커밋 SHA를 직접 적는 방법과 다시 비교한다
- CodeQL이 고칠 필요 없는 경고를 같은 이유로 반복해서 낼 때. 그 검사를 뺄 수 있는 직접 설정과 다시 비교한다
- 저장소를 비공개로 바꿀 때. CodeQL과 GitHub Actions를 무료로 쓸 수 있는지 다시 확인한다

## 참고

- [GitHub: Actions를 안전하게 쓰는 방법](https://docs.github.com/en/actions/reference/security/secure-use), [`actions.lock` 설명](https://docs.github.com/en/actions/concepts/security/workflow-dependency-lockfiles), [만드는 방법](https://docs.github.com/en/actions/how-tos/secure-your-work/lock-workflow-dependencies), [정식 출시 공지](https://blog.github.com/changelog/2026-10-28-github-actions-workflow-lockfiles-are-generally-available/)
- [GitHub: CodeQL 기본 설정과 직접 설정](https://docs.github.com/en/code-security/concepts/code-scanning/setup-types), [Java를 분석하는 방식](https://docs.github.com/en/code-security/reference/code-scanning/codeql/build-options-for-compiled-languages), [지원하는 Java 버전과 프레임워크](https://codeql.github.com/docs/codeql-overview/supported-languages-and-frameworks/)
- [GitHub: 의존성 그래프가 라이브러리를 찾는 방법](https://docs.github.com/en/code-security/concepts/supply-chain-security/dependency-graph-data), [자동 제출](https://docs.github.com/en/code-security/how-tos/secure-your-supply-chain/secure-your-dependencies/submit-dependencies-automatically), [Dependabot의 Gradle 지원 범위](https://docs.github.com/en/code-security/reference/supply-chain-security/supported-ecosystems-and-repositories)
- [GitHub: `dependabot.yml` 설정](https://docs.github.com/en/code-security/reference/supply-chain-security/dependabot-options-reference)
- [gradle/actions: 라이브러리 목록 제출](https://github.com/gradle/actions/blob/main/docs/dependency-submission.md)
