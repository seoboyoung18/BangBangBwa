# 🏠 방방봐 (BangBangBwa)

> **직접 가보지 않아도 — 라이브로 보고, AI로 확인하고, 리포트로 남긴다**
>
> 원거리 세입자를 위한 **원격 매물 검수 서비스**

<p>
  <img src="https://img.shields.io/badge/Java-21-007396?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Spring_Boot-4.1.0-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/React-19.2-61DAFB?style=flat-square&logo=react&logoColor=black" alt="React 19">
  <img src="https://img.shields.io/badge/TypeScript-5.9-3178C6?style=flat-square&logo=typescript&logoColor=white" alt="TypeScript">
  <img src="https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL">
  <img src="https://img.shields.io/badge/WebRTC-333333?style=flat-square&logo=webrtc&logoColor=white" alt="WebRTC">
</p>

**개발 기간** 2026.07.15 ~ 2026.08.09 (약 4주) · **팀 구성** 6명 (백엔드 3 / 프론트엔드 3)
**진행** SSAFY 15기 공통 프로젝트 · [포팅 매뉴얼](exec/porting-manual.md)

---

## 목차

1. [프로젝트 개요](#-프로젝트-개요)
2. [주요 기능](#-주요-기능)
3. [시스템 아키텍처](#-시스템-아키텍처)
4. [기술 스택](#-기술-스택)
5. [저장소 구조](#-저장소-구조)
6. [실행 방법](#-실행-방법)
7. [설계 원칙](#-설계-원칙)

---

## 📌 프로젝트 개요

### 문제 — 세 가지 간극

| 간극 | 내용 |
| --- | --- |
| **거리** | 타지역 이사자는 매물 하나 보는 데 하루와 왕복 교통비를 쓴다. 허탕이면 그대로 반복 |
| **정보** | 사진은 광각·보정으로 연출되고, 등기부 속 위험 신호는 비전문가에게는 그냥 종이다 |
| **경험** | 첫 계약자는 뭘 봐야 할지도, 시세 감각도 없다. 전세사기 피해가 이 집단에 몰린다 |

공통분모는 **정보 비대칭**. 그래서 매물을 "보여주는" 서비스가 아니라, 세입자가 **"확인하게 만드는"** 서비스로 접근했다.

### 핵심 아이디어

영상통화 임장은 이미 흔한 관행이다. 수요는 검증돼 있다. 문제는 **통화라서 끝나면 아무것도 남지 않는 것**.

그 통화 위에 세 개의 층을 얹었다.

```
① 구조화된 점검   양쪽이 함께 쓰는 체크리스트
② AI의 보조 시선   하자 흔적 · 서류 위험 신호
③ 자동으로 남는 기록   종료 즉시 리포트
```

> **한 문장으로 — 영상통화를 검수 프로세스로 바꾼다. 라이브는 입력이고, 제품은 리포트다.**

---

## ✨ 주요 기능

### 준비

- **세션 개설·초대** — 만료형 링크, 무설치 입장, 동반 시청 지원
- **사전 관심 등록** — 세입자의 걱정거리·질문이 그 라이브의 맞춤 체크리스트가 된다
- **입장 게이트** — 장비·회선 점검 + 캡처·음성·AI 분석 **항목별 동의**
- **서류 먼저 보기** — 라이브 전에 등기부·건축물대장 위험 요약 제공

### 진행

- **실시간 영상** — 전·후면 전환, 토치 / 불안정 시 화질 하향 → 음성 우선 → 재접속 복구
- **함께 쓰는 체크리스트** — 체크·메모 즉시 반영, "확인해 주세요" 요청 버튼
- **증거 캡처** — 저장 사실을 양쪽에 표시 (몰래 찍기 없음)
- **AI 하자 시선** — 곰팡이·균열·누수 의심 영역 표시. **판정이 아닌 후보 제안**

### 기록

- **자동 리포트** — 공간별 확인 / 의심 / 미확인 / 미답변 + 캡처 + AI 결과
- **사람의 최종 결정** — AI 결과를 승인·기각·수정하는 절차 내장
- **서류 판독** — 소유자·주소·근저당 추출 후 매물 정보와 대조해 **불일치 표시**
- **위험도 신호** — 보증금·시세·근저당을 수식으로 계산해 🟢 안전 / 🟡 주의 / 🔴 위험

### 점검 항목 설계

점검 항목을 **세 유형으로 나눠** 설계했다.

| 유형 | 예시 | 처리 방식 |
| --- | --- | --- |
| 눈으로 보는 것 | 곰팡이 · 누수 · 결로 | AI 보조 |
| 조작해서 확인하는 것 | 수전 · 창문 개폐 · 난방 | 요청 버튼 |
| 물어서 확인하는 것 | 연식 · 관리비 · 수리 약속 | 답변이 기록으로 |

측정이 불가능한 항목은 **절차로 치환**했다. 수압은 물 받는 시간으로, 채광은 촬영 시각 + 밝기 기록으로. *잴 수 없는 것을 재는 척하지 않는다.*

---

## 🏗 시스템 아키텍처

```mermaid
flowchart TB
    subgraph Client["클라이언트"]
        FE["React 19 SPA<br/>Vite · TanStack Query · Zustand"]
    end

    subgraph EC2["AWS EC2 (Ubuntu)"]
        NGINX["Nginx<br/>TLS 종료 · 정적 서빙"]
        API["Spring Boot 4.1<br/>REST API :8081"]
        TURN["coturn 4.6<br/>TURN :3478"]
    end

    subgraph External["외부 서비스"]
        S3["AWS S3<br/>이미지 · 서류 · 캡처"]
        GMS["SSAFY GMS<br/>Claude API"]
        RUNPOD["RunPod<br/>YOLO 하자 탐지"]
        OAUTH["Kakao · Google<br/>OAuth"]
        PUBLIC["서울 열린데이터광장<br/>중개사 등록번호 검증"]
    end

    DB[("PostgreSQL")]

    FE -->|HTTPS| NGINX
    NGINX --> API
    FE <-.->|WebRTC 미디어| TURN
    FE <-.->|시그널링 WebSocket| API
    API --> DB
    API --> S3
    API --> GMS
    API --> OAUTH
    API --> PUBLIC
    FE --> RUNPOD

    style API fill:#6DB33F,color:#fff
    style FE fill:#61DAFB,color:#000
    style DB fill:#4169E1,color:#fff
```

### 서류 AI 분석 파이프라인

업로드 응답을 기다리게 하지 않기 위해, 분석은 **트랜잭션 커밋 이후 비동기**로 실행된다.

```mermaid
sequenceDiagram
    participant U as 사용자
    participant C as DocumentController
    participant S as DocumentService
    participant S3 as AWS S3
    participant L as AnalysisEventListener
    participant G as GmsDocumentAnalysisClient
    participant AI as Claude (GMS)

    U->>C: POST 서류 업로드
    C->>S: 저장 요청
    S->>S3: 원본 업로드
    S->>S: Document 저장 (status=PENDING)
    S-->>C: 즉시 응답 202
    C-->>U: 업로드 완료

    Note over S,L: 트랜잭션 COMMIT
    S->>L: DocumentUploadedEvent<br/>(AFTER_COMMIT · @Async)
    L->>S3: presigned GET URL 발급
    L->>G: 분석 요청 (URL 전달)
    G->>AI: /v1/messages<br/>type=document, source=url
    AI-->>G: JSON (위험도 · 근저당 · 불일치)
    G-->>L: AnalysisResult
    L->>S: status=COMPLETED 갱신
```

---

## 🛠 기술 스택

### Backend

| 영역 | 기술 | 선택 이유 |
| --- | --- | --- |
| 언어 · 런타임 | **Java 21** (Gradle toolchain) | Record·Sealed·Pattern matching으로 DTO/도메인 표현력 확보 |
| 프레임워크 | **Spring Boot 4.1** (WebMVC) | 팀 전원이 학습한 스택. 트랜잭션 이벤트·비동기·검증이 표준으로 제공 |
| 영속성 | **Spring Data JPA** + PostgreSQL | 도메인 모델 중심 설계. 성능이 필요한 지점만 네이티브 쿼리로 내려씀 |
| 인증 | **Spring Security** + OAuth2 Client / Resource Server, JWT | 카카오·구글 소셜 로그인 + 무상태 토큰 인증 |
| 파일 | **AWS SDK v2 (S3)** · Presigner | 원본은 비공개 버킷, 외부 전달은 만료형 presigned URL |
| 문서 | **springdoc-openapi 3.0** | 프론트와의 계약을 Swagger UI로 동기화 |
| PDF | **openhtmltopdf** | HTML/CSS로 리포트 레이아웃 작성 → PDF 렌더 |
| 실시간 | **Spring WebSocket** | WebRTC 시그널링 |

### Frontend

| 영역 | 기술 |
| --- | --- |
| 코어 | React 19.2 · TypeScript 5.9 · Vite 8 |
| 서버 상태 | TanStack Query 5 |
| 클라이언트 상태 | Zustand 5 |
| 스타일 | Tailwind CSS 4 · Radix UI · CVA |
| 모션 | Framer Motion 12 |
| 실시간 | WebRTC (getUserMedia / RTCPeerConnection) |

### Infra

| 영역 | 기술 |
| --- | --- |
| 서버 | AWS EC2 (Ubuntu) |
| 컨테이너 | Docker · Docker Compose |
| 웹서버 | Nginx (호스트 TLS 종료 → 컨테이너 프록시) |
| 미디어 중계 | coturn 4.6 (TURN/STUN) |
| 스토리지 | AWS S3 |
| AI | SSAFY GMS(Claude) · RunPod(YOLO) |

---

## 📂 저장소 구조

```
BangBangBwa/
├── backend/                    Spring Boot API 서버
│   └── src/main/java/com/backend/bangbangbwa/
│       ├── common/             공통 예외 · 응답 래퍼
│       ├── config/             Security · S3 · Async 설정
│       ├── controller/         REST 컨트롤러 (14개)
│       ├── domain/
│       │   ├── agent/          중개사 인증 (등록번호 공공데이터 검증)
│       │   ├── checklist/      점검 체크리스트
│       │   ├── detection/      AI 하자 탐지 결과
│       │   ├── document/       서류 업로드 · AI 분석 · PDF
│       │   ├── favorite/       관심 매물
│       │   ├── meeting/        라이브 세션 예약
│       │   ├── oauth/          카카오 · 구글 소셜 로그인
│       │   ├── property/       매물 CRUD · 검색 · 이미지
│       │   ├── report/         검수 리포트 생성
│       │   ├── session/        WebRTC 세션
│       │   └── user/           회원
│       └── security/           JWT 필터 · 인증 principal
│
├── frontend/                   React SPA
│   ├── src/
│   ├── Dockerfile              Node 24 빌드 → nginx:alpine 서빙
│   ├── docker-compose.yml      web · coturn 서비스
│   └── nginx.conf              SPA 라우팅 · gzip · 자산 캐싱
│
├── infra/
│   └── coturn/                 TURN 서버 설정 · 기동 스크립트
│
└── exec/
    └── porting-manual.md       배포 · 환경 변수 · 외부 서비스 문서
```

---

## 🚀 실행 방법

> 상세한 배포 절차와 환경 변수 목록은 **[포팅 매뉴얼](exec/porting-manual.md)** 참고

### 사전 요구사항

- JDK 21 · Node.js 24 · pnpm 11 · Docker

### Backend

```bash
cd backend

# 환경 변수 주입 후 실행 (필수 값은 application.yaml 참고)
export DB_USERNAME=... DB_PASSWORD=... JWT_SECRET=...
export AWS_S3_BUCKET=... GMS_KEY=...
export KAKAO_CLIENT_ID=... KAKAO_CLIENT_SECRET=... KAKAO_REDIRECT_URI=...
export GOOGLE_CLIENT_ID=... GOOGLE_CLIENT_SECRET=... GOOGLE_REDIRECT_URI=...

./gradlew bootRun
```

API 문서: `http://localhost:8080/swagger-ui.html`

### Frontend

```bash
cd frontend
cp .env.example .env      # 각 콘솔에서 발급한 키를 채운다
pnpm install
pnpm dev                  # http://localhost:5173
```

> 개발 모드에서는 `vite-plugin-signaling.ts`가 WebRTC 시그널링 WebSocket 서버를 Vite dev 서버에 내장한다 (방당 최대 2명).

### 배포 (EC2)

```bash
# 프론트 + TURN 서버 기동
cd frontend
docker compose up -d --build

# coturn은 공인 IP가 바뀔 때마다 재실행 필요
TURN_USERNAME=bangbangbwa TURN_CREDENTIAL=$(openssl rand -hex 16) \
  bash ../infra/coturn/setup.sh
```

> ⚠️ `TURN_CREDENTIAL`은 `frontend/.env`의 `VITE_TURN_CREDENTIAL`과 **반드시 같은 값**이어야 한다.

---

## 🎯 설계 원칙

예상되는 약점을 미리 원칙으로 세워두고 개발했다.

| 원칙 | 의미 |
| --- | --- |
| **기록이 제품이다** | "영상통화랑 뭐가 다르냐"에 대한 답. 모든 기능은 *리포트에 무엇이 남는가*를 기준으로 설계 |
| **AI는 찾고, 판단은 사람이 한다** | 위험도는 검증 가능한 수식으로. AI는 추출·요약·후보 제안까지. 승인·기각 절차와 "법률 자문 아님" 고지 내장 |
| **측정할 수 없으면 절차로 푼다** | 수압·소음·채광에 억지 AI를 붙이지 않는다. **한계 인정이 신뢰의 근거** |
| **동의 없는 기록은 없다** | 입장 시 항목별 동의, 캡처 양측 표시, 서류 개인정보 마스킹 |
| **좁게 맞히고 수직으로 넓힌다** | 1차 타겟은 원거리 이사자. 이번 범위는 공급자 확보가 아닌 **가치 검증까지** |

---

## 👥 팀 구성

| 파트 | 인원 | 담당 |
| --- | --- | --- |
| Backend | 3명 | 매물·서류·리포트 도메인, 인증, AI 연동, 인프라 |
| Frontend | 3명 | 라이브 세션 UI, WebRTC, 체크리스트, 지도·검색 |

이 저장소는 SSAFY GitLab에서 진행한 팀 프로젝트를 이전한 것으로, **모든 팀원의 커밋 이력이 그대로 보존**되어 있습니다.

**본인(서보영) 담당 영역** — 매물(property) · 관심 매물(favorite) · 서류 AI 분석(document) 도메인
자세한 기여 내용은 **[포트폴리오 문서](PORTFOLIO.md)** 참고

---

## 📄 문서

- **[PORTFOLIO.md](PORTFOLIO.md)** — 담당 역할 · 기여도 · 문제 해결 사례
- **[exec/porting-manual.md](exec/porting-manual.md)** — 배포 · 환경 변수 · 외부 서비스

---

<sub>본 서비스의 AI 분석 결과는 참고 자료이며 법률 자문이 아닙니다.</sub>
