# 방방봐 — 백엔드 개발 포트폴리오

**서보영** · Backend

---

## 1. 프로젝트 개요

### 안전한 원격 매물 검수를 위한 라이브 점검 플랫폼

`2026.07.15 ~ 2026.08.09` · `6인 팀 (백엔드 3 / 프론트엔드 3)`

원거리 세입자가 집을 직접 보러 가지 않고도 계약 판단을 내릴 수 있도록, **영상통화를 구조화된 검수 프로세스로 바꾸는 서비스**입니다. 라이브 중 확인한 것·놓친 것·답변받지 못한 것이 종료 즉시 리포트로 남습니다.

### 배경 · 대상

| 구분 | 내용 |
| --- | --- |
| **대상** | 타지역으로 이사하는 세입자, 특히 부동산 계약 경험이 없는 첫 계약자 |
| **문제** | ① 매물 하나 보는 데 하루와 왕복 교통비 ② 사진은 연출되고 등기부는 비전문가에게 해독 불가 ③ 무엇을 봐야 하는지 모름 |
| **목표** | 정보 비대칭 해소 — 매물을 *보여주는* 서비스가 아니라 세입자가 *확인하게 만드는* 서비스 |

### 주요 기능

`실시간 라이브 임장` `공동 편집 체크리스트` `AI 하자 탐지` `등기부·건축물대장 AI 판독` `위험도 3단계 판정` `자동 검수 리포트` `매물 등록·검색·지도` `중개사 등록번호 검증`

---

## 2. 담당 역할 및 기여도

### 담당 도메인 — 매물 · 관심 매물 · 서류 AI 분석

백엔드 3명 중 **매물 라이프사이클 전체와 서류 AI 분석 파이프라인**을 단독으로 설계·구현했습니다.

| 지표 | 수치 |
| --- | --- |
| 커밋 | **88개** (병합 제외, 2026.07.17 ~ 08.08) |
| 신규 작성 Java 파일 | **56개** |
| 담당 도메인 파일 | **49개** (`property` · `favorite` · `document`) |
| 설계·구현 REST API | **19개 엔드포인트** |

### 세부 기여

<table>
<tr><th width="120">영역</th><th>구현 내용</th></tr>
<tr>
<td><b>매물<br/>(property)</b></td>
<td>
• 매물 등록 / 수정 / 삭제(soft delete) / 상태 변경 API<br/>
• 다중 조건 검색 — 키워드·시군구·거래유형·방종류·보증금 범위 + <b>인근 역명 검색</b><br/>
• 지도 영역(bounding box) 기반 매물 조회<br/>
• 필터 옵션 동적 조회 API<br/>
• 이미지 S3 업로드 · 순서 관리 · 삭제 후 재정렬<br/>
• 편의시설(<code>PropertyEnvironment</code>) 엔티티 설계 및 등록·조회 연동<br/>
• 거래유형 변경 시 보증금 필수·좌표쌍·층수 <b>병합 검증</b> 로직
</td>
</tr>
<tr>
<td><b>관심 매물<br/>(favorite)</b></td>
<td>
• <code>FavoriteProperty</code> 엔티티·레포지토리 설계<br/>
• 저장 / 해제 / 목록 조회 API를 <b>멱등 POST·DELETE</b>로 설계<br/>
• 목록·상세 응답의 <code>saved</code> 필드를 로그인 사용자 기준으로 실연동<br/>
• 관심 매물 목록 대표 이미지(썸네일) 단일 쿼리 조회
</td>
</tr>
<tr>
<td><b>서류 AI 분석<br/>(document)</b></td>
<td>
• 등기부등본·건축물대장 업로드 → AI 분석 → 결과 조회 <b>전체 파이프라인 설계</b><br/>
• Claude API 연동 클라이언트 구현 — 권리관계 추출·매물 정보 대조·위험도 판정 프롬프트 설계<br/>
• 트랜잭션 커밋 이후 <b>비동기 분석</b> 이벤트 구조<br/>
• S3 presigned URL 기반 문서 전달 방식<br/>
• 분석 결과를 <b>합본 PDF</b>로 생성해 다운로드 제공
</td>
</tr>
</table>

---

## 3. 사용 기술과 선택 이유

| 기술 | 사용처 | 왜 이 기술인가 |
| --- | --- | --- |
| **Spring Data JPA** | 도메인 전반 | 매물–이미지–편의시설–서류가 얽힌 연관관계를 객체 모델로 표현. 단, 성능이 걸리는 지점은 네이티브 쿼리로 내려써 ORM에 종속되지 않도록 함 |
| **PostgreSQL** | 운영 DB | `ON CONFLICT DO NOTHING`(멱등 삽입), `DISTINCT ON`(그룹별 첫 행) 등 **경합·N+1 문제를 DB 레벨에서 푸는 기능**이 필요했음 |
| **AWS S3 + Presigner** | 이미지·서류 저장 | 서류는 개인정보가 포함되므로 버킷을 비공개로 두고, 외부 전달이 필요할 때만 **만료형 presigned URL**을 발급 |
| **Spring `@TransactionalEventListener`** | 서류 분석 트리거 | 단순 `@Async`는 트랜잭션 커밋 전에 실행되어 경합이 발생. `AFTER_COMMIT` 단계로 **커밋된 데이터만 분석**하도록 보장 |
| **Claude API** (교육기관 제공 게이트웨이 경유) | 서류 판독 | 등기부등본은 표·주석이 섞인 비정형 PDF. OCR + 규칙 파싱 대신 **문서를 직접 입력받아 구조화 JSON으로 출력**하는 방식이 정확도·개발 속도 모두 유리 |
| **openhtmltopdf** | 리포트 PDF | HTML/CSS로 레이아웃을 잡을 수 있어, 한글 폰트 임베딩·워터마크·머리글 등 문서 서식 요구를 빠르게 충족 |
| **JPA 비관적 락** (`PESSIMISTIC_WRITE`) | 이미지 개수 제한 | 짧은 임계 구역이고 충돌 시 재시도가 아니라 **거절**이 맞는 상황이라 낙관적 락보다 적합 |

---

## 4. 문제 해결 사례

### 사례 1 — 서류 AI 분석 요청이 크기 제한에 걸리는 문제

#### 🔴 문제 인식

서류 PDF를 **base64로 인코딩해 요청 본문에 인라인**하는 방식으로 구현했는데, 다음 두 가지가 겹쳤습니다.

- base64는 원본 대비 약 **1.33배**로 부풀어, 10MB PDF가 약 13.3MB JSON 문자열이 됨
- 인코딩을 위해 **파일 전체를 서버 메모리(byte[])에 올려야** 했고, 동시 업로드 시 메모리 부담이 그대로 누적

여기에 더해, 실패 시 로그에 예외 타입만 남아 **게이트웨이 거절인지 프롬프트 문제인지 구분이 불가능**했습니다.

#### 🟢 해결 방안

문서를 **보내는** 대신 **가져가게** 하는 구조로 전환했습니다.

```java
// 이전: base64 인라인 — 요청 본문이 파일 크기에 비례
Map.of("type", "document",
       "source", Map.of("type", "base64",
                        "media_type", "application/pdf",
                        "data", Base64.getEncoder().encodeToString(fileBytes)))

// 이후: presigned URL 전달 — AI 서버가 S3에서 직접 다운로드
Map.of("type", "document",
       "source", Map.of("type", "url", "url", documentUrl))
```

S3 `Presigner`로 **만료 시간이 붙은 GET URL**을 발급해 전달했습니다. 버킷은 비공개를 유지하면서도 AI 서버만 한시적으로 접근할 수 있습니다.

```java
GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
        .signatureDuration(duration)          // 분석에 필요한 시간만 유효
        .getObjectRequest(getObjectRequest)
        .build();
```

진단 가능성 확보를 위해, 실패 시 **응답 본문 앞부분을 잘라 로그에 남기도록** 했습니다.

```java
private static final int LOG_SNIPPET_LENGTH = 500;   // 실패 원인 판별용 미리보기
```

#### 📈 개선 성과

| 항목 | 이전 | 이후 |
| --- | --- | --- |
| 요청 본문 크기 | 파일 크기 × 1.33 (10MB → 약 13.3MB) | **URL 문자열만 — 파일 크기와 무관** |
| 서버 메모리 | 파일 전체를 byte[]로 적재 | **적재 불필요** |
| 업로드 상한 | 크기 제한에 막혀 상향 불가 | **5MB → 10MB 상향** |
| 실패 진단 | 예외 타입만 기록 | 응답 본문 미리보기로 **원인 구분 가능** |

---

### 사례 2 — 비동기 분석의 실행 시점 설계 *(도전 사례)*

#### 🔴 문제 정의

서류 판독은 수 초~수십 초가 걸립니다. 업로드 API가 이를 동기로 기다리면 사용자에게는 버튼이 멈춘 것처럼 보이므로, **설계 단계에서부터 분석을 비동기로 분리**하기로 했습니다.

문제는 *어떻게* 비동기로 만드느냐였습니다. 가장 단순한 선택은 `@Async` 하나를 붙이는 것이지만, 여기엔 눈에 잘 띄지 않는 함정이 있다고 판단했습니다.

> 서비스 메서드에 `@Async`를 걸면 **트랜잭션이 커밋되기 전에 비동기 스레드가 먼저 실행**될 수 있습니다.
> 이 경우 ① 아직 DB에 반영되지 않은 문서를 조회해 실패하거나, ② 더 나쁘게는 **롤백될 문서를 분석**하게 됩니다.
> 둘 다 재현이 어렵고 타이밍에 따라 간헐적으로만 드러나는 결함입니다.

#### 🟢 적용한 설계

`@TransactionalEventListener`의 **`AFTER_COMMIT` 단계**에 `@Async`를 결합해, *커밋이 확정된 이후에만* 별도 스레드에서 분석이 시작되도록 했습니다.

```java
@Component
@RequiredArgsConstructor
public class DocumentAnalysisEventListener {

    private final DocumentAnalysisProcessor processor;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDocumentUploaded(DocumentUploadedEvent event) {
        processor.process(event.documentId(), event.documentType(), event.address());
    }
}
```

서비스 계층은 저장 후 **이벤트만 발행**하고 즉시 반환합니다. 상태는 `PENDING → COMPLETED`로 관리해 프론트가 진행 상황을 표시할 수 있게 했습니다.

#### 📈 결과

- 업로드 API가 **AI 분석 시간과 무관하게 즉시 응답** — 사용자는 업로드 직후 다음 작업 진행 가능
- 커밋 전 실행으로 생길 수 있는 **경합 조건을 설계 단계에서 원천 차단** (해당 결함이 실제로 발생한 적 없음)
- 분석 실패가 업로드 트랜잭션에 영향을 주지 않도록 **책임 분리**
- 상태를 `PENDING → COMPLETED`로 관리해 프론트가 진행 상황을 폴링으로 표시

---

### 사례 3 — 관심 매물 토글이 중복 클릭에서 뒤집히는 문제

#### 🔴 문제 인식

관심 매물을 `PATCH` **토글 방식**으로 구현했는데 두 가지 결함이 있었습니다.

1. **멱등하지 않음** — 네트워크 재시도나 따닥 클릭이 발생하면 같은 요청이 두 번 처리되어 상태가 의도와 반대로 뒤집힘
2. **TOCTOU 경합** — `exists()`로 확인한 뒤 `insert`하는 사이에 다른 요청이 끼어들면 유니크 제약 위반 예외 발생

#### 🟢 해결 방안

**HTTP 의미에 맞게 동작을 분리**하고, 경합 해소를 DB에 위임했습니다.

| 이전 | 이후 |
| --- | --- |
| `PATCH /properties/{id}/favorites` (토글) | `POST /properties/{id}/favorites` (저장) <br/> `DELETE /properties/{id}/favorites` (해제) |

`POST`와 `DELETE` 모두 **몇 번을 호출해도 결과가 같도록** 멱등하게 만들었습니다. 삽입은 애플리케이션에서 검사하지 않고, PostgreSQL의 `ON CONFLICT DO NOTHING`으로 처리했습니다.

```java
@Modifying
@Query(value = """
        INSERT INTO favorite_property (user_id, property_id, created_at)
        VALUES (:userId, :propertyId, now())
        ON CONFLICT (user_id, property_id) DO NOTHING
        """, nativeQuery = true)
void insertIgnoreConflict(@Param("userId") Long userId,
                          @Param("propertyId") Long propertyId);
```

#### 📈 개선 성과

- 중복 클릭·네트워크 재시도에도 **최종 상태가 항상 동일**
- 확인 후 삽입(2쿼리) → **단일 원자적 쿼리**로 축소, 경합 구간 자체가 사라짐
- 중복 키 예외 처리 분기 제거로 서비스 코드 단순화

---

### 사례 4 — 매물 목록의 썸네일 조회 N+1

#### 🔴 문제 인식

매물 목록·관심 매물 목록에 대표 이미지를 추가하면서, **매물 하나마다 이미지 테이블을 조회**하는 구조가 만들어졌습니다. 목록 20건이면 `목록 1회 + 이미지 20회 = 21회` 쿼리입니다.

단순히 `IN` 절로 묶는 것만으로는 부족했습니다. 필요한 건 **매물별로 `sequence`가 가장 작은 이미지 1장씩**이라, 전체 이미지를 가져와 애플리케이션에서 그룹핑하면 불필요한 행을 대량으로 읽게 됩니다.

#### 🟢 해결 방안

PostgreSQL의 **`DISTINCT ON`**을 사용해, 매물별 첫 이미지만 DB에서 골라 한 번에 가져오도록 했습니다.

```java
/**
 * 여러 매물의 첫 번째 이미지(sequence 최소)를 한 번에 조회합니다.
 * 목록 조회의 N+1을 방지하기 위한 용도입니다.
 */
@Query(value = """
        SELECT DISTINCT ON (property_id) property_id, image_url
          FROM property_image
         WHERE property_id IN (:propertyIds)
         ORDER BY property_id, sequence ASC
        """, nativeQuery = true)
List<Object[]> findFirstImagesByPropertyIds(@Param("propertyIds") List<Long> propertyIds);
```

#### 📈 개선 성과

| 목록 건수 | 이전 쿼리 수 | 이후 쿼리 수 |
| --- | --- | --- |
| 20건 | **21회** (1 + N) | **2회** (목록 1 + 썸네일 1) |
| N건 | 1 + N | **2 (고정)** |

- 목록 크기와 무관하게 **쿼리 수가 상수로 고정**
- 필요한 행만 DB에서 선별해 전송량도 함께 감소

---

### 사례 5 — 동시 업로드 시 이미지 개수 상한이 뚫리는 문제

#### 🔴 문제 인식

매물당 이미지 개수에 상한이 있는데, `count()`로 확인한 뒤 `insert`하는 구조라 **동시 요청이 들어오면 두 요청 모두 검사를 통과**해 상한을 초과했습니다.

#### 🟢 해결 방안

이미지가 아니라 **매물 행을 잠그는** 방식으로 임계 구역을 만들었습니다. 이미지 행을 잠그면 아직 없는 행은 잠글 수 없어 경합이 남지만, 매물 행은 항상 존재하므로 확실한 직렬화 지점이 됩니다.

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
        SELECT p FROM Property p
        WHERE p.id = :id
          AND p.deletedAt IS NULL
        """)
Optional<Property> findByIdForUpdate(@Param("id") Long id);
```

낙관적 락 대신 비관적 락을 택한 이유는, 이 상황에서 충돌의 올바른 처리가 **재시도가 아니라 거절**이고 임계 구역이 매우 짧기 때문입니다.

추가로, 이미지 삭제 시 `sequence`에 구멍이 생기는 문제(`1,2,4,5`)를 **벌크 UPDATE 한 번**으로 정리했습니다.

```java
@Modifying(clearAutomatically = true, flushAutomatically = true)
@Query("""
        UPDATE PropertyImage pi
        SET pi.sequence = pi.sequence - 1
        WHERE pi.property.id = :propertyId
          AND pi.sequence > :sequence
        """)
void shiftSequenceAfterDeletion(@Param("propertyId") Long propertyId,
                                @Param("sequence") int sequence);
```

`clearAutomatically`·`flushAutomatically`를 함께 지정해, 벌크 연산이 영속성 컨텍스트를 우회하면서 생기는 **데이터 불일치를 차단**했습니다.

#### 📈 개선 성과

- 동시 요청에도 이미지 개수 상한이 **항상 보장**
- 삭제 후 순서 재정렬을 행마다 처리하지 않고 **단일 쿼리**로 해결
- 검증 기준을 5MB·JPEG/PNG/WEBP로 통일하고 저장 경로 규칙을 정렬해 일관성 확보

---

## 5. 보안 관련 적용 사항

| 항목 | 적용 내용 |
| --- | --- |
| **설정값 외부화** | DB 계정, JWT 시크릿, S3 버킷, OAuth 클라이언트 시크릿, AI API 키를 전부 환경 변수로 분리. `application.yaml`에는 **키 값이 단 하나도 존재하지 않음** |
| **비공개 스토리지** | 서류는 개인정보 포함 자산이므로 S3 버킷을 비공개로 유지하고, 접근이 필요한 순간에만 **만료형 presigned URL** 발급 |
| **소프트 삭제** | 매물 삭제를 `deletedAt` 기반 soft delete로 처리하고, 모든 조회 쿼리에 `deletedAt IS NULL` 조건을 강제 |
| **입력 검증** | `@Pattern`으로 공백 문자열 우회 차단, 거래유형별 필수값·좌표쌍·층수 **병합 검증**, 파일 크기·MIME 타입 화이트리스트 |
| **자격증명 정리** | 공개 저장소 이전 시 커밋에 남아 있던 TURN 자격증명·API 키를 플레이스홀더로 치환하고 실행 시 주입 방식으로 전환 |

```yaml
# application.yaml — 모든 민감값을 환경 변수로 주입
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/bangbangbwa
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
jwt:
  secret: ${JWT_SECRET}
gms:
  api-key: ${GMS_KEY}
```

---

## 6. 배운 점

**"어디서 푸느냐"가 코드의 복잡도를 결정한다.**
관심 매물 중복 문제를 애플리케이션에서 `exists → insert`로 풀려 했을 때는 경합·예외 처리 분기가 계속 늘어났습니다. `ON CONFLICT DO NOTHING`으로 DB에 위임하자 코드가 한 줄로 줄고 경합 자체가 사라졌습니다. 썸네일 N+1을 `DISTINCT ON`으로 푼 것도, 비관적 락으로 임계 구역을 만든 것도 같은 결의 판단이었습니다. **문제를 가장 잘 다룰 수 있는 계층으로 내려보내는 것**이 방어 코드를 쌓는 것보다 낫다는 걸 반복해서 확인했습니다.

**비동기는 "언제 시작하는가"가 절반이다.**
응답 지연을 없애는 것만 생각하면 `@Async` 한 줄로 충분해 보였습니다. 하지만 트랜잭션 경계를 따져보니, 커밋 전에 스레드가 출발하면 롤백될 데이터를 분석하는 결함이 생길 수 있었습니다. 재현이 어렵고 간헐적으로만 드러나는 종류라 **터진 뒤에 고치기 가장 나쁜 유형**이라고 판단해, 설계 시점에 `AFTER_COMMIT`으로 막았습니다. 비동기에서는 *무엇을 분리할지*보다 **언제 시작할지**가 더 까다로운 문제라는 걸 배웠습니다.

**실패를 진단할 수 없으면 고칠 수도 없다.**
AI 분석이 실패했을 때 예외 타입만 남아 원인 파악에 오래 걸렸습니다. 응답 본문 미리보기를 로그에 추가한 뒤에야 요청 크기 문제라는 걸 특정할 수 있었고, presigned URL 전환으로 이어졌습니다. **관측 가능성이 개선의 전제**라는 걸 체감했습니다.

---

<sub>저장소 · 실행 방법 · 아키텍처 → [README.md](README.md)</sub>
