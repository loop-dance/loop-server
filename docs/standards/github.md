---
date: 2026-12-31
notion: https://app.notion.com/p/441f42243511813e8162cf18f8ce8bdb
---

# GitHub 협업

`loop-server` 저장소에서 작업을 시작해 `main`으로 배포할 때까지 적용한다.

## 결정

| 항목 | 결정 | 이유 |
| --- | --- | --- |
| 작업을 시작할 때 | 저장소의 이슈 템플릿(개발 작업·버그 신고)으로 이슈를 만들고 담당자를 지정한다. 제목은 커밋 형식, 본문에는 배경과 완료 조건을 적는다(권장). 작업 진행 상황은 이슈 목록으로 보고 GitHub Projects(작업 보드)는 쓰지 않는다. 노션에는 팀 전체 일정을 두고, API의 진행 상태는 [API 명세](https://app.notion.com/p/API-445f42243511805885bcdd3c757d5d53)에 적는다 | 서버 개발자가 세 명이라 이슈만으로 충분하다. [ADR](../adr/0056-issues-only.md) |
| 브랜치를 딸 때 | `develop`(저장소의 기본 브랜치)에서 `종류/이슈번호-영문-설명`으로 딴다. 예: `feat/12-lesson-list`. `main`은 배포한 코드다 | `develop`에 모은 코드를 함께 확인한 뒤 배포한다. [브랜치 구성](https://app.notion.com/p/441f42243511818ba9b3dfe3bed8e86b), [이름](../adr/0055-branch-and-commit-names.md) |
| 커밋할 때 | 의미 있는 작업 단위로 `종류: 설명`, 설명은 한국어로 쓴다. `feat`(기능), `fix`(버그), `refactor`(코드 정리), `test`(테스트), `docs`(문서), `chore`(설정·빌드) | 목록만 보고 무엇이 바뀌었는지 안다. [ADR](../adr/0055-branch-and-commit-names.md) |
| PR을 올리기 전에 | 리뷰하는 사람이 순서대로 읽을 수 있게 커밋을 정리한다. 앞 커밋의 실수를 고친 커밋은 그 커밋에 합치고, 넣었다가 되돌린 커밋은 지우고, 여러 작업이 섞인 커밋은 나눈다. 이미 이렇게 되어 있으면 그대로 올린다. push한 브랜치를 정리했으면 `--force-with-lease`(원격에 내가 모르는 커밋이 있으면 거절하는 강제 push)로 올린다 | merge commit으로 합치므로 중간 커밋도 `develop`과 `main`에 그대로 남는다. [ADR](../adr/0055-branch-and-commit-names.md) |
| PR을 올릴 때 | `develop`으로 올린다. PR 하나에는 기능 하나만 담는다. 제목은 커밋 형식, 본문은 PR 템플릿을 채운다. `Closes #12`는 꼭 적는다. 환경변수를 추가하거나 바꿨으면 이름, 용도, 적용할 환경, 필수 여부도 꼭 적는다. 무엇을 왜 바꿨는지, 확인 방법, DB 변경은 적기를 권장한다 | `Closes #12`를 적은 PR을 합치면 12번 이슈가 닫힌다. 환경변수를 적지 않으면 서버에 값을 등록하지 못해 배포가 멈춘다. [ADR](../adr/0056-issues-only.md) |
| PR을 올린 뒤에 | 강제 push하지 않는다. 고칠 것은 새 커밋으로 올리고, `develop`의 새 커밋은 merge로 가져온다 | 리뷰하던 커밋이 바뀌면 어디까지 봤는지 알 수 없다 |
| 리뷰할 때 | PR의 리뷰어로 나머지 개발자 두 명을 지정한다. `CODEOWNERS`(리뷰어를 자동 지정하는 파일)에 있는 사람은 자동으로 지정되고, 나머지는 직접 추가한다. 리뷰어는 의견 앞에 `p1`(꼭 수정), `p2`(권장), `p3`(질문)을 붙인다. PR을 합친 뒤에 받은 `p1` 의견은 새 PR로 반영한다. AI 리뷰는 쓰지 않는다 | 합친 뒤에라도 나머지 두 사람이 바뀐 코드를 알게 한다. [ADR](../adr/0057-merge-without-approval.md) |
| 합치기 전에 올린 사람이 볼 것 | 기획과 API 명세대로 동작하는지, 회원의 데이터를 조회하는 조건에 로그인한 회원의 ID가 있는지, 조회(GET) API가 데이터를 바꾸지 않는지, 지우거나 기대값을 바꾼 테스트가 있으면 그 이유. SQL 파일이 있으면 파일의 순서가 가장 뒤인지([SQL 파일의 순서](setup.md)), 이전 버전의 앱도 바뀐 테이블을 그대로 읽고 쓸 수 있는지 | 이 다섯 가지는 자동 검사가 찾지 못한다. AI가 작성한 코드도 올린 사람이 확인한다. [ADR](../adr/0057-merge-without-approval.md) |
| 합칠 때 | 승인을 기다리지 않고 올린 사람이 합친다. `develop`과 `main` 모두 PR에서 `./gradlew check`가 통과한 것을 보고 합친다. 통과하지 않아도 GitHub가 막지 않으므로 직접 확인한다. 합친 뒤 문제가 보이면 합친 사람이 바로 고치거나 되돌린다 | PR을 올린 사람은 승인을 기다리지 않아도 되고, 다른 사람은 깨진 코드를 받지 않는다. [ADR](../adr/0057-merge-without-approval.md) |
| AI에게 맡길 때 | 코드, 테스트, 커밋, PR까지 맡긴다. PR을 합치거나, 배포하거나, 저장소·서버·AWS의 설정을 바꾸는 일은 사람이 시켰을 때만 AI가 한다. AI에게 PR을 합치라고 할 때는 `#12를 합쳐 줘`처럼 PR 번호를 알려 준다. 비밀값과 사용자 정보는 AI에게 입력하지 않는다 | AI가 다른 PR로 잘못 알고 합치는 것을 막는다 |
| GitHub Actions의 workflow를 고칠 때 | workflow에 Action을 추가하거나 Action의 버전을 바꾸면 `gh actions-lock`을 실행하고, 바뀐 `.github/workflows/actions.lock`을 같은 PR에 커밋한다. `actions.lock`은 직접 고치지 않는다 | Action을 만든 사람의 계정이 도용되어도 우리가 확인한 코드만 실행된다. [ADR](../adr/0069-github-security.md) |
| 보안 경고가 왔을 때 | CodeQL(코드에서 취약점을 찾는 GitHub 도구)의 경고는 PR을 올린 사람이 고치고, 고칠 필요가 없으면 GitHub에 이유를 적고 닫는다. Dependabot(취약한 라이브러리를 알려 주는 GitHub 기능)이 만든 보안 PR은 검사를 통과하면 바로 합친다. Dependabot이 PR 없이 알림만 보내면 Spring Boot를 최신 4.2.x로 올린다 | CodeQL의 경고가 있어도 PR은 합쳐지므로 사람이 확인해야 한다. Tomcat처럼 Spring Boot가 가져오는 라이브러리에는 Dependabot이 PR을 만들지 않는다. [ADR](../adr/0069-github-security.md) |
| 라이브러리 버전을 올릴 때 | 1/24부터 Dependabot이 한 달에 한 번 올리는 PR로 받는다. Spring Boot 4.3이나 메이저 버전은 이슈를 만들어 사람이 올린다 | 공개 전후에는 보안 패치 외에 버전을 바꾸지 않는다. [ADR](../adr/0069-github-security.md) |
| 배포할 때 | `develop`을 개발 서버에서 확인한 뒤 `develop` → `main` PR을 올린다. 운영 배포는 [CI/CD](https://app.notion.com/p/445f42243511813d89c9d91289bbec4a)에 따라 다른 팀원 한 명이 승인한다. 이전 버전으로 되돌리는 배포도 한 명이 승인한다 | 확인한 코드만 배포한다. [ADR](https://app.notion.com/p/441f42243511818ba9b3dfe3bed8e86b) |
| 문제가 났을 때 | 합친 PR을 되돌리는 PR(revert)을 올린다. PR에 SQL 파일이 있었으면 SQL 파일은 지우지 않고 남겨 두고, 테이블은 새 SQL 파일로 바로잡는다. 되돌렸던 변경을 고쳐서 다시 넣을 때는 revert PR을 한 번 더 revert한 뒤 코드를 고친다. 긴급 수정도 평소처럼 `develop`에서 브랜치를 따 고치고, 개발 서버에서 확인한 뒤 `main`으로 올려 다른 팀원 한 명의 승인을 받아 배포한다. 비밀값이 저장소에 올라가면 그 키부터 재발급한다 | 급하게 고친 코드도 확인하고 배포한다. [CI/CD 실행 규칙](https://app.notion.com/p/445f42243511813d89c9d91289bbec4a)과 같다. 되돌렸던 변경을 다시 넣을 때 빠지는 코드가 없게 한다 |
| 저장소 설정(처음 한 번) | 저장소는 공개로 만들고 라이선스는 두지 않는다. merge commit만 허용한다. `main`과 `develop`에는 보호 규칙을 걸지 않고, 직접 push하지 않는 것과 검사를 통과한 뒤 합치는 것은 서로 지킨다. 작업 브랜치는 자동 삭제한다. 비밀값 탐지·push 차단, Dependabot 보안 알림·수정 PR, Gradle 라이브러리 목록 자동 제출, CodeQL 기본 설정, 외부인의 PR은 승인해야 Actions가 실행되는 설정, 개발자 2단계 인증을 켠다. `gh actions-lock`을 실행해 만든 `.github/workflows/actions.lock`을 커밋한다 | 세 명이라 합치는 규칙은 서로 지키면 된다. 비밀값 유출과 취약점은 사람이 놓치기 쉬워 무료 기능으로 막는다. [ADR](../adr/0057-merge-without-approval.md) |

## 예시

```text
이슈 #12 → develop에서 feat/12-lesson-list → develop으로 PR (Closes #12)
→ merge commit → 개발 서버에서 확인 → develop → main PR
```
