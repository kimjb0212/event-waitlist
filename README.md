# 행사 대기자 관리 (event-waitlist)

행사를 만들고 참가 신청을 받으며, 정원이 차면 자동으로 대기자로 등록하고 취소가 생기면 대기 1순위를 참가자로 올려 주는 Spring Boot 웹 애플리케이션입니다.

![메인 화면](docs/screenshot.png)

## 주요 기능

- 행사 생성 / 목록 조회 / 삭제
- 참가 신청: 정원이 남으면 참가자, 정원이 차면 대기자로 등록
- 신청 취소: 참가자가 취소하면 대기 1순위가 자동으로 참가자로 승급
- 이메일로 사람 구분: 이름이 같아도 이메일이 다르면 다른 사람으로 처리
- 중복 신청 방지: 이메일의 앞뒤 공백과 대소문자를 무시하고 비교
- 입력값 검증: 행사 이름/정원, 참가자 이름/이메일 형식 검사 후 한국어 오류 메시지 반환
- 데이터를 H2 파일 DB에 저장하여 서버를 재시작해도 유지

## 기술 스택

- Java 21
- Spring Boot 4.2.0 (Spring MVC, Spring Data JPA, Bean Validation)
- H2 Database (파일 모드)
- Maven
- 프론트엔드: 순수 HTML + JavaScript (`src/main/resources/static/index.html`)
- 테스트: JUnit 5, MockMvc

## 실행 방법

1. 저장소를 클론하고 IntelliJ에서 프로젝트를 엽니다.
2. `EventWaitlistApplication`을 실행합니다.
3. 브라우저에서 `http://localhost:8080` 으로 접속합니다.

데이터는 프로젝트 폴더의 `data/eventdb`에 저장됩니다.
H2 콘솔은 `http://localhost:8080/h2-console` 에서 확인할 수 있으며, JDBC URL은 `jdbc:h2:file:./data/eventdb` 입니다.

## API

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/events` | 행사 목록 조회 |
| GET | `/events/{id}` | 행사 단건 조회 |
| POST | `/events` | 행사 생성 (`name`, `capacity`) |
| POST | `/events/{id}/join` | 참가 신청 (`name`, `email`) |
| POST | `/events/{id}/cancel` | 신청 취소 (`email`로 찾음) |
| GET | `/events/{id}/status` | 남은 자리와 참가자/대기자 현황 |
| DELETE | `/events/{id}` | 행사 삭제 |

## 테스트

`EventApiTest`에 MockMvc 기반 API 테스트 12개가 있으며, 테스트는 메모리 DB를 사용하므로 실제 파일 DB와 분리되어 있습니다.

- 행사 생성/삭제와 입력값 검증
- 정원 초과 시 대기자 등록, 취소 시 대기자 승급
- 같은 이름·다른 이메일이면 둘 다 신청
- 이메일의 공백/대소문자가 달라도 중복 신청 차단
- 이메일 형식 오류 시 400 반환

## 트러블슈팅

### 1. 동명이인을 구분할 수 없는 문제

- 문제: 처음에는 참가자를 이름 문자열로만 저장해서, 같은 이름이면 중복 신청으로 막혔습니다.
- 해결: 참가자를 이름과 이메일을 가진 `Participant`(`@Embeddable`) 객체로 바꾸고, 중복 검사와 취소를 이메일 기준으로 변경했습니다.

### 2. 공백이 포함된 이메일이 형식 오류로 거절되는 문제

- 문제: 이메일 앞뒤 공백을 `trim()`으로 지우는 코드가 서비스에 있었지만, `@Email` 검증이 먼저 실행되어 공백이 붙은 이메일이 400으로 거절되었습니다. 테스트 2개가 실패하며 발견했습니다.
- 해결: `ParticipantRequest` 레코드의 컴팩트 생성자에서 요청 객체가 만들어지는 순간 `trim()`을 적용해, 검증 전에 공백이 정리되도록 했습니다.

## 개선하고 싶은 점

- 참가자 이메일이 목록에 그대로 노출되므로 마스킹 처리
- 취소 시 본인 확인 (현재는 이메일만으로 취소 가능)