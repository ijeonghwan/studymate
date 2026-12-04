# 구조 및 설계 판단

```mermaid
flowchart LR
    Client[Swagger 또는 API Client] --> Dispatcher[DispatcherServlet]
    Dispatcher --> Guard[AuthInterceptor: 세션 및 CSRF]
    Guard --> Controller[Controller: 요청 DTO 검증]
    Controller --> Service[Service: 소유권 및 도메인 로직]
    Service --> Mapper[MyBatis Mapper + XML SQL]
    Mapper --> DB[(MySQL / H2 Demo)]
    Service --> DTO[응답 DTO]
    DTO --> Client
```

- **Controller**: 경로·메서드·상태 코드·Location 헤더, DTO validation 담당.
- **Service**: 본인 여부, 분석식, 트랜잭션 담당. 기본 읽기 전용, 쓰기 메서드에 `@Transactional` 적용.
- **Mapper**: 모든 DB CRUD를 XML SQL로 수행. 사용자 값은 `#{}` 바인딩을 사용하며 `${}` SQL 문자열 치환을 사용하지 않음.
- **Domain**: Mapper 전용 내부 mutable 객체. 단순성을 위해 public 필드를 사용하며 API에 직접 반환하지 않음.
- **DTO**: Java record로 요청/응답을 분리. 비밀번호 해시는 응답 타입에 포함되지 않음.
- **Exception handler**: 예상 오류를 상태 코드에 매핑. 예상하지 못한 오류는 서버 로그에 기록하고 일반 메시지만 응답.

## 인증 흐름

1. CSRF 조회에서 익명 세션과 UUID 토큰 생성.
2. 가입/로그인 포함 변경 요청마다 동일 세션의 토큰을 검사.
3. BCrypt로 검증한 후 세션 ID 교체, 회원 ID만 세션에 보관.
4. 보호 요청마다 회원의 현재 존재 여부 확인. 탈퇴한 계정의 다른 세션도 차단.
5. 데이터 조회/수정 시 Service에서 소유권 검사. 쓰기 SQL에서도 member_id 조건 사용.
6. 로그아웃/탈퇴 시 현재 세션 무효화. 30분 비활성 세션 만료.

동일한 서비스 인스턴스에서 HttpSession을 사용합니다. 여러 인스턴스로 확장한다면 Spring Session 등 공유 세션 저장소가 필요합니다.

## 범위와 확장

현재 서버는 학습용 프로젝트로 로그인 요청 속도 제한, 비밀번호 변경·재설정, 이메일 검증,
관리자/신고 기능, 공유 세션, 목표 변경 이력, 부하 테스트는 포함하지 않습니다.
이 기능들을 구현했다고 주장하지 않습니다.

우선 확장 과제는 (1) 목표 이력을 저장하여 과거 목표로 통계 계산, (2) 학습 챌린지 참여,
(3) 생성된 학습 계획을 사용자 확인 후 저장하는 기능입니다.

## GMS AI 계층

`AiController → AiCoachService → GmsResponsesClient → GMS /v1/responses`

- AI 분석은 `AnalysisService`의 본인 통계만 전달합니다. 식별자·닉네임·비밀번호·메모는 제외합니다.
- AI 계획은 선택 과목과 기간·하루 가능 시간만 전달합니다.
- `AiRequestLimiter`는 회원별 60초 호출 제한과 전체 동시 요청 제한을 적용합니다.
- GMS 어댑터는 Bearer 인증, JSON 스키마, 연결/읽기 시간 제한, 외부 오류 변환을 담당합니다.
- AI 출력은 DTO 검증 후 날짜/과목/분량 규칙을 다시 확인합니다.
- 외부 호출은 DB 트랜잭션 밖에서 실행하며 AI 응답으로 데이터를 자동 변경하지 않습니다.
- 요청과 응답·키를 로그에 남기지 않고, `store: false`를 요청합니다. GMS 자체 로그/보관 정책은 별도입니다.
- 제한 상태는 단일 서버 메모리에 있으며 재시작하면 초기화됩니다. 다중 서버에서는 공유 저장소가 필요합니다.
