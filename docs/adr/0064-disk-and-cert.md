---
date: 2026-12-31
notion: https://app.notion.com/p/446f4224351181cda1d7fb3b8a34b409
---

# 디스크는 CloudWatch Agent로, 인증서는 GitHub Actions로 확인한다

## 배경

EC2의 디스크가 가득 차면 새 이미지를 내려받지 못해 배포가 실패한다. 그런데 CloudWatch가 기본으로 모으는 EC2 지표에는 디스크 사용률이 없다. HTTPS 인증서는 [네트워크와 HTTPS](https://app.notion.com/p/445f4224351181eeb5cff94de326e176)에 따라 Certbot이 자동으로 갱신하지만, Certbot이 갱신에 실패하거나 Nginx가 새 인증서를 읽지 않아도 인증서가 만료될 때까지 아무도 모를 수 있다. UptimeRobot 무료 요금제는 인증서 만료를 알려 주지 않는다. 디스크 사용률을 모으는 방법과 인증서 만료를 미리 아는 방법을 정해야 했다.

판단 기준: 확인하는 프로그램이 멈춘 것도 알 수 있는지, 비용, 새로 만들 코드의 양

## 결정

### 디스크

`dev`와 `prod`의 EC2에 각각 CloudWatch Agent(EC2 안의 지표를 CloudWatch로 보내는 AWS 프로그램)를 설치해 디스크 사용률과 메모리 사용률을 CloudWatch로 보낸다. 디스크 사용률이 80%를 넘거나 CloudWatch가 지표를 받지 못하면 [이메일로 알린다](0005-cloudwatch-and-sentry.md). 디스크가 20GB면 80%일 때 4GB가 남아 오래된 이미지를 지울 시간이 있다. 셸 스크립트로 확인하는 방법이 더 간단하지만, 스크립트가 멈추면 알림도 오지 않아 멈춘 것을 알 수 없다.

### 인증서

GitHub Actions가 하루에 한 번 `prod`와 `dev`의 주소에 접속해 인증서를 확인한다. 인증서의 남은 기간이 10일보다 짧거나 접속에 실패하면 디스코드로 알린다. Certbot은 유효 기간이 90일인 인증서를 만료 30일 전부터 갱신하므로, 남은 기간이 10일보다 짧으면 20일 동안 새 인증서가 적용되지 않은 것이다.

## 후보 비교

### 디스크 사용률을 모으는 방법

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **CloudWatch Agent** (선택) | 지표가 오지 않는 것도 알림으로 받는다. 메모리 사용률도 함께 모은다. EC2 두 대의 지표 4개와 알람 2개는 무료 한도 안이다 | EC2에 프로그램을 설치하고 EC2에 지표를 보내는 권한을 줘야 한다. 로컬에서 재 보니 메모리를 약 28MB 썼다 |
| `/actuator/health`의 디스크 검사 | 새로 설치할 것이 없다 | 디스크가 부족하면 서버 전체가 비정상으로 보인다. 배포할 때 하는 상태 확인도 실패해 고친 코드를 배포하기 어렵다 |
| 정해진 시간마다 실행하는 셸 스크립트 | 코드가 몇 줄이고 비용이 들지 않는다 | 스크립트가 멈춘 것을 알 수 없다 |

### 인증서 만료를 확인하는 방법

| 후보 | 장점 | 단점 |
| --- | --- | --- |
| **GitHub Actions** (선택) | 비용이 들지 않는다. 사용자처럼 서버 밖에서 접속해 확인한다. 파일 하나를 PR로 리뷰한다 | 저장소에 60일 동안 활동이 없으면 GitHub가 정해진 시간의 실행을 끈다 |
| AWS Lambda | 저장소에 활동이 없어도 계속 실행된다 | 코드와 실행 일정을 AWS에 따로 만들어야 한다 |
| EC2의 갱신 작업이 실패를 알리게 하기 | 갱신에 처음 실패했을 때 바로 안다 | 갱신 작업이 아예 실행되지 않으면 알림도 오지 않는다 |

## 트레이드오프

- 디스크 확인이 멈춘 것까지 아는 대신, EC2마다 관리할 프로그램이 하나씩 늘어난다.
- 인증서를 확인하는 코드가 짧은 대신, GitHub Actions가 꺼지면 인증서 확인도 멈춘다.

## 다시 볼 때

- 저장소에 두 달 가까이 커밋이 없을 것 같을 때. 인증서 확인을 Lambda로 옮긴다
- 인증서의 유효 기간이 짧아질 때. Let's Encrypt는 2027-02-10부터 기본 유효 기간을 64일로 줄인다. 알림을 보내는 기준 10일이 그때도 맞는지 확인한다

## 참고

- [CloudWatch Agent 설정](https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/CloudWatch-Agent-Configuration-File-Details.html), [CloudWatch 요금](https://aws.amazon.com/cloudwatch/pricing/)
- [Certbot: 인증서 갱신](https://eff-certbot.readthedocs.io/en/stable/using.html#renewing-certificates), [Let's Encrypt: 64일 인증서](https://letsencrypt.org/2026/10/07/64-day-certs.html)
- [GitHub Actions: `schedule`](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule), [UptimeRobot 요금](https://uptimerobot.com/pricing/)
