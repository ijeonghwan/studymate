# REST API 명세

Base URL: `http://localhost:8080`. JSON 요청은 `Content-Type: application/json`.
인증은 `JSESSIONID` 세션 쿠키입니다. **모든 POST/PUT/DELETE**는 `X-CSRF-TOKEN`이 필요합니다.
먼저 `GET /api/auth/csrf`를 호출하고 동일한 쿠키 저장소에서 받은 토큰을 사용합니다.
Swagger의 Authorize 입력값은 JWT가 아니라 이 CSRF 토큰입니다.

| Method | URI | 인증 | 성공 | 기능 |
|---|---|---|---|---|
| GET | /api/auth/csrf | 공개 | 200 | 토큰/초기 세션 발급 |
| POST | /api/members | 공개+CSRF | 201 | 회원가입 |
| POST | /api/auth/login | 공개+CSRF | 200 | 로그인 |
| POST | /api/auth/logout | 필요 | 204 | 세션 종료 |
| GET | /api/members/me | 필요 | 200 | 내 정보 |
| PUT | /api/members/me | 필요 | 200 | 닉네임/목표 수정 |
| DELETE | /api/members/me | 필요 | 204 | 탈퇴 |
| GET | /api/subjects | 공개 | 200 | 과목 목록 |
| GET | /api/study-records | 필요 | 200 | 내 기록 목록 |
| GET | /api/study-records/{id} | 본인 | 200 | 상세 |
| POST | /api/study-records | 필요 | 201 | 작성 |
| PUT | /api/study-records/{id} | 본인 | 200 | 수정 |
| DELETE | /api/study-records/{id} | 본인 | 204 | 삭제 |
| GET | /api/study-analysis | 본인 | 200 | 분석 |
| GET | /api/posts | 필요 | 200 | 게시글 목록 |
| GET | /api/posts/{id} | 필요 | 200 | 게시글 상세 |
| POST | /api/posts | 필요 | 201 | 게시글 작성 |
| PUT | /api/posts/{id} | 작성자 | 200 | 게시글 수정 |
| DELETE | /api/posts/{id} | 작성자 | 204 | 게시글/댓글 삭제 |
| GET | /api/posts/{postId}/comments | 필요 | 200 | 댓글 목록 |
| GET | /api/posts/{postId}/comments/{id} | 필요 | 200 | 댓글 상세 |
| POST | /api/posts/{postId}/comments | 필요 | 201 | 댓글 작성 |
| PUT | /api/posts/{postId}/comments/{id} | 작성자 | 200 | 댓글 수정 |
| DELETE | /api/posts/{postId}/comments/{id} | 작성자 | 204 | 댓글 삭제 |

## GMS AI API

| Method | URI | 인증 | 성공 | 기능 |
|---|---|---|---|---|
| GET | /api/ai/status | 필요 | 200 | 키 설정 여부 (키 값 미노출) |
| POST | /api/ai/weekly-review | 필요+CSRF | 200 | 본인 기록 1~31일 AI 분석 |
| POST | /api/ai/study-plan | 필요+CSRF | 200 | 1~7일 AI 학습 계획 제안 |

GMS_KEY 설정과 별도 오류/요청/응답 명세는 [AI 가이드](ai-extension.md)를 참고하세요.
AI 두 POST API는 DB 리소스를 생성하지 않으므로 200을 반환합니다.

DB 리소스 생성 API는 `Location` 헤더를 반환합니다. 삭제/로그아웃 204 응답에는 본문이 없습니다.

## 요청 DTO

| API | 요청 필드 |
|---|---|
| 회원가입 | username: 영문·숫자·밑줄 4~30자, password: 8~64자/UTF-8 최대 72바이트, nickname: 1~40자, dailyGoalMinutes: 1~1440 |
| 로그인 | username, password |
| 프로필 수정 | nickname, dailyGoalMinutes |
| 학습 작성·수정 | subjectId: 존재하는 과목 ID, studyDate: yyyy-MM-dd/오늘 이전, minutes: 1~1440, focusLevel: 1~5, memo: 0~1000자 (필수 키) |
| 게시글 작성·수정 | title: 공백 제외 1~120자, content: 공백 제외 1~5000자 |
| 댓글 작성·수정 | content: 공백 제외 1~1000자 |

아이디는 소문자로 정규화하여 대소문자 중복을 막습니다. 비밀번호는 정규화하지 않습니다.
알 수 없는 JSON 필드는 400으로 처리합니다. PUT은 위 필드를 모두 보내야 합니다.
minutes는 **개별 학습 기록**의 시간이며 하루 합계의 상한은 별도로 두지 않습니다. 중복 기록에 유의하세요.

## 조회 파라미터

- 목록: `page=0&size=20`. page는 0~100000, size는 1~100입니다.
- 기록 목록: 선택 `from=yyyy-MM-dd&to=yyyy-MM-dd`. 양 끝 날짜를 포함합니다.
- 분석: 필수 `from`, `to`. 양 끝 포함 1~366일, 미래 기간 불가.
- 기록은 날짜 내림차순/ID 내림차순, 게시글은 ID 내림차순, 댓글은 ID 오름차순입니다.

```json
{"items":[],"page":0,"size":20,"total":0}
```

## 분석 계산식

- `days = 종료일 - 시작일 + 1`
- `totalMinutes = 해당 기간 본인 기록 minutes 합계`
- `goalMinutes = 현재 프로필 dailyGoalMinutes × days`
- `achievementRate = totalMinutes / goalMinutes × 100` (상한 없이 소수점 2자리)
- `score = min(100, round(achievementRate))`
- `averageFocus = Σ(minutes × focusLevel) / Σ(minutes)` (시간 가중 평균)
- `effectiveMinutes = Σ(minutes × focusLevel / 5)` (서비스의 단순 참고 지표)
- `activeDays = 기록이 존재하는 서로 다른 날짜 수`

기록이 없을 때 평균 집중도와 점수는 0입니다. **현재 목표를 과거 기간에도 적용**하며 목표 이력은 저장하지 않습니다.
효율 시간과 점수는 학습 성취도나 실제 실력에 대한 객관적 평가가 아닙니다.
예: 목표 60분 × 2일, 120분(집중도 5) + 30분(집중도 3)이면 총 150분,
달성률 125%, 점수 100점, 평균 집중도 4.6, 효율 시간 138분입니다.

## 오류

```json
{
  "timestamp":"2026-11-13T02:00:00Z",
  "status":400,
  "code":"VALIDATION_ERROR",
  "message":"입력값을 확인해 주세요.",
  "path":"/api/study-records",
  "fields":{"minutes":"must be greater than or equal to 1"}
}
```

400 검증·형식 오류, 401 인증 실패, 403 소유권·CSRF 오류, 404 데이터 없음,
405 메서드 불일치, 409 중복/무결성 충돌, 415 잘못된 Content-Type, 500 서버 오류.
`fields`는 필드별 검증 오류일 때만 값이 있습니다. SQL/비밀번호/스택 추적은 응답에 노출하지 않습니다.
Spring CORS에서 거절하는 preflight는 MVC 예외 처리 전 단계이므로 프레임워크의 403 응답을 사용합니다.

요청을 직접 실행하려면 `requests/api.http` 또는 `requests/smoke.py`를 참고하세요.
