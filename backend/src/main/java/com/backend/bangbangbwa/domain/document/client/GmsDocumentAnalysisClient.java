package com.backend.bangbangbwa.domain.document.client;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.document.entity.DocumentType;
import com.backend.bangbangbwa.domain.document.entity.RiskLevel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class GmsDocumentAnalysisClient implements DocumentAnalysisClient {

    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final int MAX_TOKENS = 2000;

    private static final String REGISTER_SYSTEM_PROMPT = """
            너는 부동산 권리관계 분석 전문가다. 첨부된 등기부등본 또는 건축물대장을 분석해
            아래 항목을 추출하고, 제공된 매물 정보와 대조해 위험도를 판정하라.

            [추출]
            - 소유자명, 부동산 표시(주소)
            - 근저당권: 채권자, 채권최고액, 설정일 (복수 가능)
            - 압류 / 가압류 / 가처분 / 경매개시 여부
            - 신탁 등기 여부
            - (건축물대장) 위반건축물 여부, 용도

            [대조]
            - 등기부 부동산 표시 주소와 제공된 매물 주소 일치 여부(addressMatches)
            - 소유자 일치 여부(ownerMatches) — 판단 불가 시 true 로 두지 말고 근거를 reasons 에 남겨라

            [위험도 판정]
            - 위험: 압류·가압류·경매·신탁 존재 / 주소 불일치 / 근저당 채권최고액 과다
            - 주의: 소액 근저당만 존재 / 경미한 불일치 / 위반건축물
            - 안전: 권리침해 없음, 정보 일치

            반드시 아래 JSON 스키마로만 응답하라. 코드블록·설명 없이 JSON 객체만 출력하라.
            {
              "documentType": "등기부등본 | 건축물대장",
              "owner": "소유자명",
              "ownerMatches": true,
              "addressMatches": true,
              "mortgages": [{ "creditor": "", "maxClaim": 0, "date": "" }],
              "seizures": [],
              "trust": false,
              "violationBuilding": false,
              "riskLevel": "안전 | 주의 | 위험",
              "summary": "한 줄 요약",
              "reasons": ["판정 근거"]
            }
            """;

    private static final String CONTRACT_SYSTEM_PROMPT = """
            너는 부동산 임대차 계약 검토 전문가다. 첨부된 임대차계약서에서
            임차인(세입자)에게 불리하거나 법적으로 위험한 조항을 찾아, 각 조항의
            문제점과 위험도를 판정하라.

            [검토 관점]
            - 보증금 반환 조건 (반환 시기·금액을 임대인 재량에 맡기는지)
            - 위약금·손해배상 (과다 몰수, 편면적 부담)
            - 계약 해지·갱신 (임대인 일방 해지, 갱신 거절, 과도한 퇴거 기한)
            - 원상복구 범위 (통상 사용에 따른 마모까지 전가)
            - 관리비·수선 부담 (임의 인상, 임대인 수선의무 전가)
            - 분쟁·소송 제한 (관할 편면 지정, 소송 제기 금지 등)
            주택임대차보호법·민법·약관규제법 위반 소지도 함께 지적하라.

            [판정]
            - 위험: 강행법규 위반/무효 소지 또는 임차인에게 현저히 불리
            - 주의: 다소 불리하나 협의 여지 있음
            - 안전: 문제 없음

            반드시 아래 JSON 스키마로만 응답하라. 코드블록·설명 없이 JSON 객체만 출력하라.
            {
              "documentType": "임대차계약서",
              "riskLevel": "안전 | 주의 | 위험",
              "summary": "한 줄 요약",
              "findings": [
                { "clause": "제N조", "issue": "문제점", "riskLevel": "안전 | 주의 | 위험", "reason": "근거(관련 법 조항 포함)" }
              ]
            }
            """;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public GmsDocumentAnalysisClient(
            @Value("${gms.base-url}") String baseUrl,
            @Value("${gms.api-key}") String apiKey,
            @Value("${gms.model}") String model
    ) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public AnalysisResult analyze(
            byte[] pdfBytes,
            DocumentType documentType,
            DocumentContext context
    ) {
        String base64Pdf = Base64.getEncoder().encodeToString(pdfBytes);
        String userText = buildUserText(documentType, context);

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "max_tokens", MAX_TOKENS,
                "system", systemPrompt(documentType),
                "messages", List.of(Map.of(
                        "role", "user",
                        "content", List.of(
                                Map.of(
                                        "type", "document",
                                        "source", Map.of(
                                                "type", "base64",
                                                "media_type", "application/pdf",
                                                "data", base64Pdf
                                        )
                                ),
                                Map.of("type", "text", "text", userText)
                        )
                ))
        );

        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri("/v1/messages")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
        } catch (RuntimeException exception) {
            throw new CustomException(ErrorCode.DOCUMENT_ANALYSIS_FAILED);
        }

        return parse(responseBody);
    }

    private String systemPrompt(DocumentType documentType) {
        return documentType == DocumentType.CONTRACT
                ? CONTRACT_SYSTEM_PROMPT
                : REGISTER_SYSTEM_PROMPT;
    }

    private String buildUserText(DocumentType documentType, DocumentContext context) {
        if (documentType == DocumentType.CONTRACT) {
            return "서류 종류: " + documentType.getValue()
                    + "\n위 임대차계약서를 분석하고, JSON 스키마로만 응답하라.";
        }
        String address = context != null && context.address() != null
                ? context.address()
                : "(주소 정보 없음)";
        return "서류 종류: " + documentType.getValue()
                + "\n매물 등록 주소: " + address
                + "\n위 서류를 분석하고, JSON 스키마로만 응답하라.";
    }

    private AnalysisResult parse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String text = root.path("content").get(0).path("text").asText();
            String json = extractJson(text);

            JsonNode result = objectMapper.readTree(json);
            RiskLevel riskLevel = RiskLevel.from(result.path("riskLevel").asText());
            String summary = result.path("summary").asText("");

            return new AnalysisResult(riskLevel, summary, json);
        } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new CustomException(ErrorCode.DOCUMENT_ANALYSIS_FAILED);
        }
    }

    private String extractJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end < 0 || end < start) {
            throw new CustomException(ErrorCode.DOCUMENT_ANALYSIS_FAILED);
        }
        return text.substring(start, end + 1);
    }
}
