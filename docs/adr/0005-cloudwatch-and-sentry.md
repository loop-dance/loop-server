---
date: 2026-12-31
notion: https://app.notion.com/p/445f4224351181d2af11f49cd9113971
---

# CloudWatch와 Sentry로 장애를 감지한다

## 배경

서비스를 공개한 뒤에는 사용자가 신고하기 전에 오류를 먼저 알아야 한다. 그런데 서버가 EC2(AWS의 가상 서버)에서 Docker로 실행되기 때문에, 새로 배포하면 이전 컨테이너의 로그가 사라진다. 그래서 로그를 어디에 저장하고, 오류를 어떤 방법으로 알릴지 정해야 했다.

판단 기준: 월 비용, 직접 관리해야 하는 것, 같은 오류를 묶어 보여주는지, 서버에 접속하지 않고 세 명 모두 볼 수 있는지

## 결정

로그는 CloudWatch Logs(AWS의 로그 저장 서비스)에 30일간 보관하고, 오류는 Sentry(오류를 수집해 알려주는 서비스)의 학생 요금제로 수집해 디스코드로 알린다. 둘 다 무료 한도 안에서 사용할 수 있고, 직접 운영할 서버가 없다.

CloudWatch만 사용하면 추가로 가입할 서비스가 없다. 하지만 오류가 늘었다는 사실만 알 수 있고, 어떤 오류인지, 처음 발생했는지, 어느 배포부터 발생했는지는 로그를 하나씩 확인해야 한다. 그래서 Sentry를 함께 사용한다.

디스크와 DB의 용량, 요금처럼 AWS가 보내는 알림은 공개하기 전에는 이메일로 받는다. AWS의 채팅 연동 기능이 디스코드를 지원하지 않아, 디스코드로 받으려면 전달하는 코드(Lambda)를 만들어 운영해야 한다. 용량과 요금은 알림을 몇 시간 늦게 봐도 조치할 시간이 있다.

## 후보 비교

### 로그 저장 위치

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **CloudWatch Logs** (선택) | 서버를 교체해도 로그가 남고, 세 명 모두 웹에서 검색할 수 있다. 수집, 보관, 검색을 합쳐 월 5GB까지 무료다. 하루 요청이 1만 건이면 로그는 월 0.1GB 정도다 | 무료 한도를 넘으면 수집하는 로그 1GB마다 0.76달러가 든다 (서울, 2026-12-30) |
| 서버 내부 파일 | 비용이 들지 않는다 | 새로 배포하면 사라지고, 확인하려면 서버에 접속해야 한다 |
| Loki(로그 저장소) 직접 운영 | 검색 기능이 좋다 | 로그를 전송하는 프로그램과 조회 화면(Grafana)까지 함께 운영해야 하고, 작은 서버의 메모리를 나눠 써야 한다 |

### 오류 알림 방법

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **Sentry 학생 요금제** (선택) | 같은 오류를 하나로 묶고 어느 배포부터 발생했는지 보여준다. 1년간 무료이고, 인원 제한이 없으며, 월 5만 건의 오류까지 수집한다 (2026-12-30) | GitHub 학생 인증(Student Developer Pack)을 받은 사람이 신청해야 한다. 디스코드 연동은 공식 문서로만 확인했고 실제 계정으로는 아직 확인하지 못했다 |
| Sentry 무료 요금제 | 가입하면 바로 사용할 수 있다 | 한 명만 사용할 수 있고 이메일로만 알린다. 여러 명이 사용하고 디스코드로 알림을 받는 요금제는 월 29달러다 (2026-12-30) |
| Prometheus와 Grafana | 응답 시간, 메모리 같은 수치를 그래프로 보고 원하는 조건으로 알린다. 무료다 | 수치를 모으는 서버와 화면을 직접 운영해야 하고, 오류의 내용은 보여 주지 않는다. EC2와 RDS(AWS의 DB 서비스)의 기본 수치는 CloudWatch에 이미 있다 |
| CloudWatch에서 `error` 로그 수로 알림 | 추가로 가입할 서비스가 없다 | 오류가 늘었다는 사실만 알려준다. 어떤 오류인지, 어느 배포부터 발생했는지는 로그에서 직접 찾아야 한다 |

### AWS가 보내는 알림을 받는 곳

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **이메일** (선택) | 코드가 필요 없다. 이메일 주소만 등록한다 | 알림을 늦게 볼 수 있다. 알림이 디스코드와 이메일 두 곳으로 나뉜다 |
| Lambda(AWS에서 작은 코드를 실행하는 서비스)로 디스코드에 전달 | 모든 알림을 한곳에서 본다 | 코드와 실행 권한을 만들고 관리해야 한다. 이 코드가 고장 나면 알림도 오지 않는다 |

## 트레이드오프

- 직접 관리할 것이 없는 대신 오류 정보가 외부 서비스로 전송된다. 검색어, 토큰, DB 오류 메시지에 포함된 값은 서버가 제거한 뒤 Sentry로 보낸다.
- 코드를 만들지 않는 대신, AWS의 용량과 요금 알림은 디스코드가 아니라 이메일에서 확인한다.

## 다시 볼 때

- 1/10까지 Sentry 학생 요금제가 승인되지 않았을 때. 이 경우 CloudWatch의 `error` 로그 수로 알린다. 서버 오류는 바로 봐야 하므로 이때는 디스코드로 전달하는 Lambda를 만든다
- 이메일로 온 AWS 알림을 늦게 봐서 문제가 커졌을 때. 디스코드로 전달하는 Lambda를 만든다
- 학생 요금제가 끝나기 전인 2027년 12월
- 서버가 여러 대로 늘어 요청 하나가 여러 서버를 거치게 될 때

## 참고

- [Docker: CloudWatch로 로그 전송](https://docs.docker.com/engine/logging/drivers/awslogs/), [로그 전송 방식](https://docs.docker.com/engine/logging/configure/)
- [CloudWatch 요금](https://aws.amazon.com/cloudwatch/pricing/), [CloudWatch Logs의 보관 기간](https://docs.aws.amazon.com/AmazonCloudWatch/latest/logs/WhatIsCloudWatchLogs.html)
- [Loki 시작하기](https://grafana.com/docs/loki/latest/get-started/)
- [Sentry 학생 요금제](https://sentry.io/for/education/), [Sentry 요금](https://sentry.io/pricing/)
- [Sentry 알림 조건](https://docs.sentry.io/product/monitors-and-alerts/alerts/create-alerts/), [Sentry 디스코드 연동](https://docs.sentry.io/organization/integrations/notification-incidents/discord/)
- [AWS 채팅 연동이 지원하는 서비스](https://docs.aws.amazon.com/chatbot/latest/adminguide/what-is.html)
