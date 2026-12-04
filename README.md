# StudyMate — 학습 기록 기반 맞춤형 학습 코칭

공부한 과목, 시간, 집중도를 기록하고 목표 달성률을 확인하는 Spring Boot REST API 프로젝트입니다.
제공된 과제의 **식단 관리·분석**을 **학습 기록 관리·분석**으로 바꿨습니다.
화면 개발이 아닌 백엔드 과제이므로 별도 JSP/프론트엔드 없이 Swagger UI로 시연합니다.

> **GitHub 저장소 안내**: 용량 문제로 빌드된 `app/studymate.jar`(약 34MB)는 저장소에 넣지 않았습니다. 아래 명령으로 먼저 빌드한 뒤 실행하세요.
>
> ```bash
> ./mvnw -DskipTests package
> mkdir -p app && cp target/*.jar app/studymate.jar
> ```

## 가장 빠른 실행 (DB 설치 불필요)

1. ZIP 압축을 풀고 `studymate` 폴더를 엽니다.
2. **JDK 17 이상**을 설치하고 `java -version`으로 확인합니다. `JAVA_HOME`도 같은 JDK로 설정합니다.
3. Windows에서는 `start-demo.cmd`를 실행합니다. 터미널에서는 아래 명령을 사용합니다.

```powershell
java -jar app/studymate.jar --spring.profiles.active=demo
```

4. 브라우저에서 <http://localhost:8080/swagger-ui/index.html>을 엽니다.

데모 모드는 H2 파일 DB를 사용합니다. 데이터는 실행 폴더의 `data/`에 저장되며 재시작 후에도 남습니다.
과제의 MySQL 요구사항을 확인할 때는 아래 MySQL 모드로 실행하세요. H2와 MySQL은 각각 독립된 데이터입니다.
미리 만든 회원은 없습니다. 아래 순서대로 직접 가입합니다.

## Swagger 시연 순서

1. `GET /api/auth/csrf` → **Try it out → Execute** → 응답의 `token` 값을 복사합니다.
2. 페이지 상단 **Authorize** → 복사한 token만 입력 → Authorize → Close.
3. `POST /api/members`에 아래 JSON으로 회원가입합니다.

```json
{"username":"student01","password":"study1234!","nickname":"공부왕","dailyGoalMinutes":120}
```

4. `POST /api/auth/login`에 아래 JSON을 보냅니다. 브라우저가 세션 쿠키를 자동 유지합니다.

```json
{"username":"student01","password":"study1234!"}
```

5. `GET /api/subjects`에서 과목 ID를 확인합니다.
6. `POST /api/study-records`에 아래 JSON을 보냅니다. 날짜는 **오늘 또는 과거 날짜**로 바꿔 주세요.

```json
{"subjectId":1,"studyDate":"2026-11-13","minutes":90,"focusLevel":4,"memo":"컬렉션과 제네릭 복습"}
```

7. 목록 → 상세 → 수정 → `GET /api/study-analysis` 순으로 테스트합니다. 분석의 from/to에 기록한 날짜를 넣습니다.
8. 게시글/댓글 작성·수정·삭제도 실행할 수 있습니다.
9. 로그아웃 후에는 세션과 CSRF 토큰이 만료됩니다. 다시 로그인하려면 1~2단계를 반복합니다.

## 기능

| 구분 | 구현 내용 |
|---|---|
| 기본 | 학습 기록 작성·목록·상세·수정·삭제, 날짜 검색, 페이징 |
| 기본 | 기간별 총 학습량, 목표 달성률, 점수, 집중도, 과목별 통계, 규칙 기반 조언 |
| 기본 | 회원가입·내 정보 조회·수정·탈퇴, 세션 로그인·로그아웃 |
| 추가 | 학습 팁 게시판 CRUD, 댓글 CRUD |
| 공통 | BCrypt, 소유권 검사, CSRF, CORS, 검증, 오류 응답, 트랜잭션, Swagger |
| 심화 구현 | GMS Responses API 기반 AI 학습 분석·1~7일 학습 계획 생성 |

**범위:** 팔로우 및 챌린지는 이번 구현에 포함하지 않았습니다. 기본 분석은 규칙 기반이며,
별도 AI API는 GMS를 호출합니다. GMS 키가 없어도 기존 회원·기록·게시판·기본 분석은 동작합니다.
원문 식단 필수 기능을 그대로 충족한 프로젝트가 아니라, 사용자의 요청에 따라 주제를 변경한 대응 프로젝트입니다.

## GMS AI 사용하기

사용자가 제공한 예제와 동일하게 `POST https://gms.ssafy.io/gmsapi/api.openai.com/v1/responses`,
모델 `gpt-6.1-sol`, `Authorization: Bearer GMS_KEY`를 사용합니다.

**Windows 간편 실행:** JDK 17 이상을 설정한 다음, 프로젝트 폴더에서 아래 명령을 실행합니다.
기존 서버가 8080을 사용 중이라면 먼저 종료하세요.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\start-ai.ps1
```

표시되는 입력창에 본인 GMS 키를 입력합니다. 입력은 가려지며 코드·파일에 저장하지 않습니다.
실행 스크립트가 새로 입력받은 키는 이 실행 프로세스에서만 사용합니다.
스크립트는 현재 `JAVA_HOME` 또는 PATH의 `java`를 사용합니다.
MySQL로 실행하려면 DB 환경 변수를 설정한 뒤 `-Profile mysql`을 추가합니다.

직접 실행할 수도 있습니다.

```powershell
$env:GMS_KEY="본인 GMS 키"
$env:GMS_MODEL="gpt-6.1-sol"
java -jar app/studymate.jar --spring.profiles.active=demo
```

Swagger에서 기존과 같이 CSRF 발급 → Authorize → 가입/로그인을 완료한 다음 **04. GMS AI 학습 코치**를 엽니다.

- `GET /api/ai/status`: 키 설정 여부 확인. `configured=true`는 키 유효성/잔여 한도를 보증하지 않습니다.
- `POST /api/ai/weekly-review`: `{ "from": "2026-11-13", "to": "2026-11-13" }` — 기록이 있는 날짜로 변경.
- `POST /api/ai/study-plan`: `{ "startDate": "2026-11-13", "days": 3, "dailyMinutes": 90, "subjectIds": [1, 2] }` — 시작일을 오늘 또는 미래로 변경.

AI는 분석 요약·잘한 점·개선점·다음 행동, 또는 날짜별 과목·분량·학습 내용을 반환합니다.
학습 계획은 제안만 반환하며 DB에 자동 저장하지 않습니다.
**외부 GMS 호출은 본인의 사용량을 소모합니다.** 자동 테스트는 가짜 응답을 사용하므로 실제 키가 필요 없습니다.
실제 GMS 키를 이용한 외부 호출은 아직 검증하지 않았습니다.
키 미설정/잘못된 키/한도 초과/시간 초과는 각각 명확한 오류로 반환하며 AI 성공 응답으로 위장하지 않습니다.

상세 설정·응답 예시는 [GMS AI 가이드](docs/ai-extension.md)를 참고하세요.

## 기술 구성

Java 17 소스 기준, Spring Boot 3.5.16, MyBatis Starter 3.0.5, MySQL 8.4,
springdoc-openapi 2.8.17, Maven Wrapper 3.9.16, H2 데모/테스트 DB.

공식 호환성 참고: [MyBatis Starter](https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/),
[springdoc v2](https://springdoc.org/v2/).
버전은 `pom.xml`에 고정되어 있습니다.

## MySQL로 실행하기

### A. Docker 사용

Docker Desktop을 실행한 뒤 프로젝트 폴더에서:

```powershell
Copy-Item .env.example .env
# .env의 DB_PASSWORD, MYSQL_ROOT_PASSWORD를 직접 바꿉니다.
docker compose up -d --wait
$env:DB_USERNAME="studymate"
$env:DB_PASSWORD=".env에 설정한 DB_PASSWORD 값"
java -jar app/studymate.jar --spring.profiles.active=mysql
```

DB 포트는 기존 MySQL과 겹치지 않도록 **3307**로 지정했습니다.
`.env`는 Docker Compose에서 읽습니다. Java 프로세스에는 위처럼 환경 변수를 별도로 전달해야 합니다.

### B. 설치된 MySQL 사용

MySQL Workbench에서 `docs/database-create.sql`의 비밀번호를 변경하고 실행해 **새 DB/계정**을 만듭니다.
기존 DB를 삭제하는 구문은 없습니다.

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/studymate?characterEncoding=UTF-8&serverTimezone=Asia/Seoul"
$env:DB_USERNAME="studymate"
$env:DB_PASSWORD="직접 설정한 비밀번호"
java -jar app/studymate.jar --spring.profiles.active=mysql
```

최초 실행 때 `schema.sql`이 테이블을 만들고 `data.sql`이 학습 과목 8개를 등록합니다.
재실행해도 테이블/기존 데이터를 삭제하지 않습니다. 서비스는 데이터가 보관되는 DB를 필요로 합니다.
향후 스키마를 변경한다면 별도의 마이그레이션을 작성해야 합니다 (`IF NOT EXISTS`는 기존 테이블을 수정하지 않음).

## 소스 수정 및 빌드

Windows PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
java -jar target/studymate-1.0.0.jar --spring.profiles.active=demo
```

macOS/Linux:

```bash
chmod +x mvnw
./mvnw test
./mvnw clean package
java -jar target/studymate-1.0.0.jar --spring.profiles.active=demo
```

Wrapper 최초 실행과 소스 빌드에는 Maven Central 인터넷 연결이 필요합니다.
동봉한 `app/studymate.jar`는 빌드된 파일로, JDK만 있으면 의존성 다운로드 없이 실행할 수 있습니다.
소스 변경 후에는 `target/`의 새 JAR를 실행하세요. `app/` JAR는 자동으로 갱신되지 않습니다.

**STS:** File → Import → Maven → Existing Maven Projects → `pom.xml`이 있는 폴더 선택 → JDK 17 이상 설정 →
`StudyMateApplication`을 Run As → Spring Boot App으로 실행합니다. 기본 프로필은 demo입니다.
MySQL 사용 시 Run Configurations에 `--spring.profiles.active=mysql`과 환경 변수를 지정합니다.

## 폴더 구조

```text
studymate/
├── app/studymate.jar          실행 JAR
├── src/main/java/com/ssafy/studymate/
│   ├── controller/           HTTP 요청, 검증, 상태 코드
│   ├── service/              도메인 로직, 분석, 트랜잭션
│   ├── mapper/               MyBatis Mapper 인터페이스
│   ├── domain/               DB 매핑 객체
│   ├── dto/                  요청/응답 record
│   ├── config/               세션, CSRF, CORS, Swagger
│   └── common/               예외 응답, 페이징
├── src/main/resources/
│   ├── mapper/*.xml          SQL 매퍼
│   ├── schema.sql            테이블·외래 키·인덱스
│   ├── data.sql              과목 데이터
│   └── application*.yml      demo/mysql 설정
├── src/test/                 기존 기능 + AI 자동 테스트 35개
├── docs/                     요구사항·API·DB·AI 설계·검증 결과
├── requests/                 HTTP 요청 예시, 실제 HTTP 점검 스크립트
├── compose.yml               로컬 MySQL
├── mvnw / mvnw.cmd           Maven Wrapper
├── start-ai.ps1              키를 숨김 입력받아 AI 활성화 실행
└── start-demo.cmd            Windows 데모 실행
```

## 환경 변수

| 변수 | 기본값/의미 |
|---|---|
| PORT | 8080 |
| DB_URL | mysql 프로필: localhost:3307/studymate |
| DB_USERNAME | studymate |
| DB_PASSWORD | mysql 프로필 필수, 코드에 저장하지 않음 |
| CORS_ORIGINS | http://localhost:5173,http://localhost:3000 |
| COOKIE_SECURE | false (로컬 HTTP), HTTPS 배포 시 true |
| GMS_KEY | AI 호출용 키. 미설정이면 AI API는 503, 기존 API는 정상 |
| GMS_API_KEY | GMS_KEY가 없을 때만 사용하는 별칭 |
| GMS_MODEL | gpt-6.1-sol |
| GMS_BASE_URL | https://gms.ssafy.io/gmsapi/api.openai.com/v1 |
| GMS_TIMEOUT_SECONDS | 60 (1~180) |
| GMS_MAX_OUTPUT_TOKENS | 4096 (256~16384) |
| GMS_REQUESTS_PER_MINUTE | 회원별 분당 5회 |
| GMS_MAX_CONCURRENT_REQUESTS | 전체 동시 2회 |

프론트엔드에서 연결할 때 모든 인증 요청에 `credentials: "include"`를 사용하고, 변경 요청에는
`X-CSRF-TOKEN` 헤더를 넣습니다. 허용한 Origin만 세션 쿠키와 함께 접근할 수 있습니다.

## 문서 및 검증

- [요구사항과 주제 대응표](docs/requirements.md)
- [API 명세와 요청 예시](docs/api.md)
- [ERD와 테이블 정의서](docs/database.md)
- [구조 및 설계 판단](docs/architecture.md)
- [GMS AI 구현·사용 가이드](docs/ai-extension.md)
- [테스트 결과 및 확인 범위](docs/test-results.md)

제출 시 지역·반·이름은 본인 정보로 채우고 ZIP 이름을 변경하세요.
예: `Framework(Back)_스터디메이트_지역_반_성명1_성명2.zip`
개인정보, 실제 DB 비밀번호, `.env`, `data/`, `target/`은 소스 제출에 넣지 않습니다.
