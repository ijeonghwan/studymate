# GMS AI 구현 및 사용 가이드

## 연결 규격

GMS의 Responses API 호출 규격을 기준으로 구현했습니다.

- URL: `https://gms.ssafy.io/gmsapi/api.openai.com/v1/responses`
- 인증: `Authorization: Bearer ${GMS_KEY}`
- 모델: `gpt-6.1-sol` (환경 변수 `GMS_MODEL`로 변경 가능)
- 요청: `model`, `instructions`, `input`, `max_output_tokens`, `store: false`, `text.format` JSON Schema
- 응답: `output` 배열에서 assistant message의 `content[type=output_text].text` 추출
- reasoning 항목을 첫 번째 텍스트로 착각하지 않고 실제 assistant 메시지를 찾습니다.

응답 파싱 및 구조화 출력 형식은 [공식 Responses API 문서](https://developers.openai.com/api/reference/resources/responses/methods/create)를 따릅니다.
GMS 모델/권한/구조화 출력 지원 여부는 실제 사용자 계정에서 확인해야 합니다.

## 실행

```powershell
# 키를 가려서 입력받는 실행 도우미
powershell -NoProfile -ExecutionPolicy Bypass -File .\start-ai.ps1

# 또는 직접 환경 변수 설정 (채팅·Git에 실제 값을 남기지 않음)
$env:GMS_KEY="본인 GMS 키"
$env:GMS_MODEL="gpt-6.1-sol"
java -jar app/studymate.jar --spring.profiles.active=demo
```

Java 17 이상이 필요합니다. `.env.example`은 설정 안내용입니다.
Java는 `.env`를 자동으로 읽지 않으므로 환경 변수 또는 실행 도우미로 키를 전달합니다.
기존 기본 데모도 프로세스에 GMS_KEY가 설정되어 있으면 AI를 사용할 수 있습니다.

## 인증

모든 AI API는 기존 세션 로그인으로 인증합니다. 두 POST API에는 CSRF 토큰도 필요합니다.
Swagger에서 CSRF 발급 → Authorize → 회원가입/로그인을 먼저 완료하세요.
GMS 키는 Swagger나 브라우저에 입력하는 토큰이 아닙니다. **서버의 환경 변수로만 설정합니다.**

## 1. AI 설정 상태

`GET /api/ai/status`

```json
{"configured":true,"provider":"GMS","model":"gpt-6.1-sol","message":"키가 설정되어 있습니다. 실제 키 유효성 및 잔여 한도는 호출 시 확인됩니다."}
```

키 값은 반환하지 않으며 상태 확인은 GMS를 호출하지 않습니다.

## 2. 학습 분석 (F716)

`POST /api/ai/weekly-review`

```json
{"from":"2026-11-13","to":"2026-11-13"}
```

- 날짜는 양 끝 포함 1~31일, 미래 날짜 불가.
- 해당 기간에 본인 학습 기록이 있어야 합니다.
- 서버가 계산한 학습 시간·집중도·목표·과목별 집계만 AI에 전달합니다.
- 닉네임·회원 ID·아이디·비밀번호·학습 메모는 전송하지 않습니다.
- 응답 `statistics`는 서버 계산값, `review`만 AI가 생성한 내용입니다.

응답 구조 예시 (AI 문구와 시간은 호출마다 다름):

```json
{
  "provider":"GMS",
  "model":"gpt-6.1-sol",
  "generatedAt":"2026-11-13T03:00:00Z",
  "statistics":{"from":"2026-11-13","to":"2026-11-13","days":1,"totalMinutes":90,"goalMinutes":120,"achievementRate":75.0,"score":75,"averageFocus":4.0,"effectiveMinutes":72.0,"activeDays":1,"bySubject":[{"subjectId":1,"subjectName":"Java","minutes":90}],"coaching":["목표까지 30분 남았습니다."]},
  "review":{
    "summary":"Java 학습을 이어갔습니다.",
    "strengths":["학습 시간을 확보했습니다.","집중도를 기록했습니다."],
    "improvements":["복습 시간을 추가해 보세요.","목표 시간을 나눠 계획해 보세요."],
    "nextActions":["오늘 배운 내용을 정리하세요.","내일 30분 복습하세요.","짧게 휴식하세요."]
  }
}
```

AI 설명 자체의 사실성을 완전히 보장할 수는 없습니다. 수치는 함께 반환되는 `statistics`를 기준으로 확인하세요.

## 3. 학습 계획 (F717)

`POST /api/ai/study-plan`

```json
{"startDate":"2026-11-13","days":3,"dailyMinutes":90,"subjectIds":[1,2]}
```

- 시작일: 오늘부터 90일 이내.
- 기간: 1~7일, 하루 학습 시간: 15~480분.
- 과목: 존재하는 과목 ID 1~3개, 중복 불가.
- 기록이 없어도 계획을 만들 수 있습니다.

응답에는 `provider`, `model`, `generatedAt`, `dailyMinutes`, 선택한 `subjects`, 아래 구조의 `plan`이 포함됩니다.

```json
{
  "summary":"Java와 Spring을 번갈아 학습하는 계획입니다.",
  "days":[
    {"date":"2026-11-13","tasks":[{"subjectId":1,"minutes":45,"topic":"컬렉션 정리"},{"subjectId":2,"minutes":45,"topic":"MVC 흐름 복습"}]},
    {"date":"2026-11-14","tasks":[{"subjectId":1,"minutes":90,"topic":"컬렉션 예제 풀기"}]},
    {"date":"2026-11-15","tasks":[{"subjectId":2,"minutes":90,"topic":"REST API 예제 작성"}]}
  ]
}
```

서버가 **날짜 순서·일수·허용 과목·선택 과목 포함 여부·일별 시간 합계**를 다시 검증합니다.
하루 합계는 요청한 dailyMinutes와 정확히 같아야 하며, 잘못된 응답은 502로 거절합니다.
계획은 제안만 반환합니다. 학습 기록이나 다른 DB 데이터로 자동 저장하지 않습니다.

## 호출 제어

| 설정 | 기본값 | 범위 |
|---|---|---|
| GMS_CONNECT_TIMEOUT_SECONDS | 5초 | 1~30초 |
| GMS_TIMEOUT_SECONDS | 60초 | 1~180초 |
| GMS_MAX_OUTPUT_TOKENS | 4096 | 256~16384 |
| GMS_REQUESTS_PER_MINUTE | 회원별 5회/60초 | 1~60회 |
| GMS_MAX_CONCURRENT_REQUESTS | 전체 2회 | 1~10회 |

외부 호출을 시도한 실패 요청도 회원별 한도에 포함됩니다. 입력 검증/키 미설정으로 거절된 요청은 포함하지 않습니다.
실패 시 자동 재시도하지 않으므로 의도하지 않은 중복 호출을 줄입니다.
요청 횟수·출력 토큰을 제한하지만 금액 단위의 총 예산 상한을 구현한 것은 아닙니다.
요청 본문/응답/키는 애플리케이션 로그에 남기지 않으며 응답 크기는 256 KiB까지 처리합니다.

## 오류 코드

| HTTP | code | 의미 |
|---|---|---|
| 400 | BAD_REQUEST / VALIDATION_ERROR | 날짜·과목·시간 오류, 기록 없음 |
| 401 / 403 | UNAUTHORIZED / CSRF_INVALID | 로그인·CSRF 문제 |
| 404 | NOT_FOUND | 선택 과목 없음 |
| 429 | AI_RATE_LIMITED / AI_BUSY | 서버의 회원별/동시 요청 제한 |
| 503 | AI_NOT_CONFIGURED | GMS_KEY 미설정 |
| 503 | AI_AUTH_ERROR | GMS 키·모델 권한 문제 |
| 503 | AI_QUOTA_EXCEEDED | GMS 측 429: 사용 한도·호출 제한 |
| 504 | AI_TIMEOUT | GMS 요청 시간 초과 |
| 502 | AI_CONNECTION_ERROR | 네트워크 연결 실패 |
| 502 | AI_PROVIDER_REQUEST_ERROR | GMS 모델·API 경로·구조화 출력 설정 문제 |
| 502 | AI_PROVIDER_ERROR | 기타 GMS 처리 오류 |
| 502 | AI_INCOMPLETE | 토큰 한도 등으로 응답 미완료 |
| 502 | AI_REFUSED | 모델이 응답하지 않음 |
| 502 | AI_INVALID_RESPONSE | JSON/DTO/계획 검증 실패 |

외부 서버의 오류 본문을 사용자 응답에 복사하지 않습니다. 기존 규칙 기반 `/api/study-analysis`는 계속 사용할 수 있습니다.

## 검증 범위

가짜 GMS HTTP 응답으로 요청 URL·Bearer 헤더·Responses 페이로드·JSON 파싱·실패 처리를 테스트했습니다.
DB 기반 AI 통합 테스트에서는 본인 기록만 사용하고 개인정보가 전송되지 않는지 확인했습니다.
실제 GMS 키가 제공되지 않았으므로 유료 모델 호출/계정별 모델 권한은 검증하지 않았습니다.
