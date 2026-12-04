# 검증 결과

검증일: 2026-11-13 (Asia/Seoul)

## GMS AI 추가 후

`mvn package` 성공. 전체 자동 테스트 **35개, 실패 0, 오류 0, 제외 0**.

| 테스트 클래스 | 개수 | 확인 내용 |
|---|---|---|
| StudyMateIntegrationTest | 13 | 기존 CRUD·인증·분석·CORS 12개 + 키 미설정 시 503 및 기존 기능 유지 |
| AiIntegrationTest | 5 | 본인 통계/개인정보 제외, 계획 조건, 입력 검증, 로그인/CSRF, 상태 응답 |
| GmsResponsesClientTest | 15 | Responses URL·헤더·페이로드·구조화 출력, 7종 HTTP 오류, 잘못된 JSON/구조, 거절/미완료, 크기 제한, 시간 초과, 키 미설정 |
| AiRequestLimiterTest | 2 | 회원별 분당 제한·만료·분리, 동시 제한·실패 후 슬롯 반환 |

AI 통합 테스트는 DB와 Controller/Service를 실행하고 GMS 경계만 모의 처리합니다.
클라이언트 테스트는 실제 GMS 대신 `MockRestServiceServer`로 HTTP 요청과 응답을 검증합니다.
테스트 프로필의 키 기본값은 빈 값이며 테스트 중 외부 GMS를 호출하지 않습니다.

**실제 GMS 키를 이용한 외부 호출은 미검증**입니다. 계정별 모델 사용 권한과 잔여 한도는 사용자가 설정 후 확인해야 합니다.
실행 환경은 Windows/JDK 25.0.4.1이며 Java 17 대상으로 컴파일했습니다. JDK 17 자체 실행은 별도 검증하지 않았습니다.

## 이전 기본 프로젝트 검증

- H2와 실제 MySQL 8.4.11에서 기존 통합 테스트 각각 12개 통과.
- 실행 JAR 실제 HTTP: 가입 → 로그인 → 기록 작성/조회 → 분석 → 삭제 → 탈퇴 → 인증 만료 확인.
- Swagger UI / OpenAPI HTTP 200.
- Maven Wrapper 3.9.16 다운로드/실행 성공.

AI 추가는 DB 스키마를 바꾸지 않았습니다. AI 추가 후 35개 테스트는 H2로 실행했으며 MySQL 전체 재실행은 하지 않았습니다.
Docker Compose 실행, macOS/Linux 실행, 대규모 부하, 다중 인스턴스 운영은 검증하지 않았습니다.

## 다시 실행

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
java -jar target/studymate-1.0.0.jar --spring.profiles.active=demo
# 별도 터미널
python requests/smoke.py http://localhost:8080
```

기본 통합 테스트는 메모리 H2 DB에서 실행됩니다. 테스트 시작마다 테스트 DB의 회원/기록/글/댓글을 지웁니다.
MySQL에서 재현하려면 반드시 테스트 전용 DB를 만들어 연결하세요.

```powershell
.\mvnw.cmd test `
  "-Dspring.datasource.url=jdbc:mysql://localhost:3307/studymate_test?serverTimezone=Asia/Seoul" `
  "-Dspring.datasource.username=테스트계정" `
  "-Dspring.datasource.password=테스트비밀번호" `
  "-Dspring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver"
```

AI 추가 후 실행 JAR 실제 HTTP도 확인했습니다: 설정 상태(false), 두 AI API의 키 미설정 503, 기존 분석 정상, 회원 탈퇴 및 Swagger 200. OpenAPI 명세는 16개 URI / 27개 작업으로 갱신했습니다.
