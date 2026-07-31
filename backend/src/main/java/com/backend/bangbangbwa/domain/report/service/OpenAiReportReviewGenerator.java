package com.backend.bangbangbwa.domain.report.service;

import com.backend.bangbangbwa.domain.checklist.dto.ChecklistItemResponse;
import com.backend.bangbangbwa.domain.checklist.dto.ChecklistResponse;
import com.backend.bangbangbwa.domain.property.storage.StorageService;
import com.backend.bangbangbwa.domain.report.dto.CaptureResponse;
import com.backend.bangbangbwa.domain.report.dto.DefectResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * SSAFY GMS 프록시를 통한 Anthropic Claude(비전) 기반 총평 생성 구현체.
 *
 * <p>체크리스트/하자 정보를 텍스트로, 캡쳐 이미지를 이미지 입력으로 함께 전달하여
 * 임차인에게 도움이 되는 한국어 총평을 생성합니다.
 * API 키가 없거나 호출에 실패하면 {@code null}을 반환합니다.
 */
@Slf4j
@Component
public class OpenAiReportReviewGenerator implements ReportReviewGenerator {

    /** 비용/용량 보호를 위해 모델에 전달할 캡쳐 이미지 최대 개수 */
    private static final int MAX_IMAGES = 10;

    /** Anthropic Messages API 버전 헤더 값 */
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private static final String SYSTEM_PROMPT = """
            너는 부동산 매물 방문 점검 리포트를 작성하는 전문가야.
            아래에 제공되는 체크리스트 결과, 하자(defect) 분석 결과, 그리고 방문 중 캡쳐된 이미지를 종합해서
            임차인이 계약 여부를 판단하는 데 도움이 되는 총평을 한국어로 작성해줘.
            - 3~5문장 분량으로 간결하게 작성해.
            - 발견된 하자와 주의할 점을 우선적으로 언급해.
            - 근거 없는 추측은 피하고, 제공된 정보에 기반해서 서술해.
            """;

    private final RestClient restClient;
    private final StorageService storageService;

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final int maxTokens;

    public OpenAiReportReviewGenerator(
            RestClient restClient,
            StorageService storageService,
            @Value("${gms.api-key:}") String apiKey,
            @Value("${gms.base-url:https://gms.ssafy.io/gmsapi/api.anthropic.com}") String baseUrl,
            @Value("${gms.model:claude-sonnet-4-6}") String model,
            @Value("${gms.max-tokens:1024}") int maxTokens
    ) {
        this.restClient = restClient;
        this.storageService = storageService;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
        this.maxTokens = maxTokens;
    }

    @Override
    public String generateReview(
            String propertyTitle,
            ChecklistResponse checklist,
            List<CaptureResponse> captures
    ) {
        if (!StringUtils.hasText(apiKey)) {
            log.warn("GMS API 키가 설정되지 않아 AI 총평 생성을 건너뜁니다.");
            return null;
        }

        List<Map<String, Object>> userContent =
                buildUserContent(propertyTitle, checklist, captures);

        // Anthropic Messages API: system은 최상위 필드, messages에는 user 메시지만 담는다.
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "system", SYSTEM_PROMPT,
                "messages", List.of(
                        Map.of("role", "user", "content", userContent)
                )
        );

        log.info(
                "[AI 요청] url={}, model={}, keyLength={}, 이미지={}장",
                baseUrl + "/v1/messages", model, apiKey.length(), userContent.size() - 1
        );
        log.info("[AI 요청] Claude로 전송되는 텍스트:\n{}", userContent.get(0).get("text"));

        AnthropicMessageResponse response = restClient.post()
                .uri(baseUrl + "/v1/messages")
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(AnthropicMessageResponse.class);

        String content = extractContent(response);

        if (!StringUtils.hasText(content)) {
            log.warn("Claude 응답에서 총평 텍스트를 찾지 못했습니다.");
            return null;
        }

        return content.trim();
    }

    private List<Map<String, Object>> buildUserContent(
            String propertyTitle,
            ChecklistResponse checklist,
            List<CaptureResponse> captures
    ) {
        List<Map<String, Object>> content = new ArrayList<>();

        content.add(Map.of(
                "type", "text",
                "text", buildTextContext(propertyTitle, checklist, captures)
        ));

        int imageCount = 0;
        if (captures != null) {
            for (CaptureResponse capture : captures) {
                if (imageCount >= MAX_IMAGES) {
                    break;
                }
                if (!StringUtils.hasText(capture.getImageUrl())) {
                    continue;
                }

                Map<String, Object> imageBlock = buildImageBlock(capture.getImageUrl());
                if (imageBlock == null) {
                    continue;
                }

                content.add(imageBlock);
                imageCount++;
            }
        }

        return content;
    }

    /**
     * 캡쳐 이미지를 private 스토리지에서 내려받아 Anthropic 이미지 블록으로 변환합니다.
     * Anthropic은 {@code data:} 접두사 없이 base64 데이터와 media_type을 분리해서 받습니다.
     * 특정 이미지를 불러오지 못하더라도 총평 생성을 막지 않도록, 실패 시 해당 이미지만 제외합니다.
     */
    private Map<String, Object> buildImageBlock(String imageUrl) {
        try {
            StorageService.BinaryContent image = storageService.download(imageUrl);
            return Map.of(
                    "type", "image",
                    "source", Map.of(
                            "type", "base64",
                            "media_type", image.contentType(),
                            "data", Base64.getEncoder().encodeToString(image.bytes())
                    )
            );
        } catch (Exception exception) {
            log.warn(
                    "캡쳐 이미지를 불러오지 못해 AI 입력에서 제외합니다. imageUrl={}",
                    imageUrl,
                    exception
            );
            return null;
        }
    }

    private String buildTextContext(
            String propertyTitle,
            ChecklistResponse checklist,
            List<CaptureResponse> captures
    ) {
        StringBuilder text = new StringBuilder();

        text.append("[매물] ")
                .append(StringUtils.hasText(propertyTitle) ? propertyTitle : "정보 없음")
                .append("\n\n");

        text.append("[체크리스트]\n");
        if (checklist == null
                || checklist.getItems() == null
                || checklist.getItems().isEmpty()) {
            text.append("- 항목 없음\n");
        } else {
            for (ChecklistItemResponse item : checklist.getItems()) {
                text.append("- ")
                        .append(item.getContent())
                        .append(" (상태: ")
                        .append(item.getStatus() == null ? "미정" : item.getStatus().name())
                        .append(")");
                if (StringUtils.hasText(item.getMemo())) {
                    text.append(" 메모: ").append(item.getMemo());
                }
                text.append("\n");
            }
        }

        text.append("\n[하자 분석 결과]\n");
        List<DefectResponse> defects = collectDefects(captures);
        if (defects.isEmpty()) {
            text.append("- 감지된 하자 없음\n");
        } else {
            for (DefectResponse defect : defects) {
                text.append("- 유형: ")
                        .append(defect.getType() == null ? "미상" : defect.getType());
                if (defect.getDescription() != null) {
                    text.append(", 설명: ").append(defect.getDescription());
                }
                if (defect.getConfidence() != null) {
                    text.append(String.format(", 신뢰도: %.2f", defect.getConfidence()));
                }
                text.append("\n");
            }
        }

        text.append("\n위 정보와 첨부된 캡쳐 이미지를 종합해서 총평을 작성해줘.");

        return text.toString();
    }

    private List<DefectResponse> collectDefects(List<CaptureResponse> captures) {
        List<DefectResponse> defects = new ArrayList<>();
        if (captures == null) {
            return defects;
        }
        for (CaptureResponse capture : captures) {
            if (capture.getDefects() != null) {
                defects.addAll(capture.getDefects());
            }
        }
        return defects;
    }

    private String extractContent(AnthropicMessageResponse response) {
        if (response == null || response.content() == null) {
            return null;
        }

        for (AnthropicMessageResponse.ContentBlock block : response.content()) {
            if ("text".equals(block.type()) && StringUtils.hasText(block.text())) {
                return block.text();
            }
        }
        return null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AnthropicMessageResponse(List<ContentBlock> content) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        private record ContentBlock(String type, String text) {
        }
    }
}
