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

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * GMS를 경유해 Anthropic Claude로 총평을 생성하는 구현체.
 *
 * <p>체크리스트와 하자 분석 결과, 압축된 캡쳐 이미지를 전달하여 임차인에게 도움이 되는
 * 한국어 총평을 생성합니다.
 * API 키가 없거나 호출에 실패하면 {@code null}을 반환합니다.
 */
@Slf4j
@Component
public class AnthropicReportReviewGenerator implements ReportReviewGenerator {

    private static final int MAX_IMAGES = 1;
    private static final int MAX_IMAGE_DIMENSION = 960;
    private static final int MAX_COMPRESSED_IMAGE_BYTES = 256 * 1024;
    private static final float INITIAL_JPEG_QUALITY = 0.72f;
    private static final float MIN_JPEG_QUALITY = 0.32f;

    private static final String SYSTEM_PROMPT = """
            너는 부동산 매물 방문 점검 리포트를 작성하는 전문가야.
            아래에 제공되는 체크리스트 결과, 하자(defect) 분석 결과와 캡쳐 이미지를 종합해서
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

    public AnthropicReportReviewGenerator(
            RestClient restClient,
            StorageService storageService,
            @Value("${gms.api-key}") String apiKey,
            @Value("${gms.base-url}") String baseUrl,
            @Value("${gms.model}") String model,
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

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "system", SYSTEM_PROMPT,
                "messages", List.of(
                        Map.of("role", "user", "content", userContent)
                )
        );

        log.info(
                "AI 총평 요청 전송: url={}, model=[{}], images={}",
                baseUrl + "/v1/messages", model, userContent.size() - 1
        );

        AnthropicMessagesResponse response;
        try {
            response = restClient.post()
                    .uri(baseUrl + "/v1/messages")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(AnthropicMessagesResponse.class);
        } catch (org.springframework.web.client.RestClientResponseException e) {
            log.error("Anthropic 호출 실패: status={}, body={}",
                    e.getStatusCode(), e.getResponseBodyAsString());
            throw e;
        }

        String content = extractContent(response);

        if (!StringUtils.hasText(content)) {
            log.warn("Anthropic 응답에서 총평 텍스트를 찾지 못했습니다.");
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
        int imageCount = 0;

        if (captures != null) {
            for (CaptureResponse capture : captures) {
                if (imageCount >= MAX_IMAGES) {
                    break;
                }
                if (!StringUtils.hasText(capture.getImageUrl())) {
                    continue;
                }

                CompressedImage image = downloadAndCompress(capture.getImageUrl());
                if (image == null) {
                    continue;
                }

                content.add(Map.of(
                        "type", "image",
                        "source", Map.of(
                                "type", "base64",
                                "media_type", "image/jpeg",
                                "data", Base64.getEncoder().encodeToString(image.bytes())
                        )
                ));
                imageCount++;
            }
        }

        content.add(Map.of(
                "type", "text",
                "text", buildTextContext(propertyTitle, checklist, captures)
        ));
        return content;
    }

    private CompressedImage downloadAndCompress(String imageUrl) {
        try {
            StorageService.BinaryContent original = storageService.download(imageUrl);
            BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(original.bytes()));
            if (decoded == null) {
                log.warn("지원하지 않는 이미지라 AI 입력에서 제외합니다. imageUrl={}", imageUrl);
                return null;
            }

            BufferedImage resized = resizeAndConvertToRgb(decoded);
            byte[] compressed = compressJpeg(resized);
            if (compressed.length > MAX_COMPRESSED_IMAGE_BYTES) {
                log.warn(
                        "압축 후에도 이미지가 너무 커 AI 입력에서 제외합니다. imageUrl={}, bytes={}",
                        imageUrl, compressed.length
                );
                return null;
            }

            log.debug(
                    "AI 이미지 압축 완료: imageUrl={}, originalBytes={}, compressedBytes={}",
                    imageUrl, original.bytes().length, compressed.length
            );
            return new CompressedImage(compressed);
        } catch (Exception exception) {
            log.warn("이미지 압축에 실패해 AI 입력에서 제외합니다. imageUrl={}", imageUrl, exception);
            return null;
        }
    }

    private BufferedImage resizeAndConvertToRgb(BufferedImage source) {
        double scale = Math.min(
                1.0,
                (double) MAX_IMAGE_DIMENSION / Math.max(source.getWidth(), source.getHeight())
        );
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));

        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private byte[] compressJpeg(BufferedImage image) throws IOException {
        byte[] best = new byte[0];
        for (float quality = INITIAL_JPEG_QUALITY;
             quality >= MIN_JPEG_QUALITY;
             quality -= 0.10f) {
            best = writeJpeg(image, quality);
            if (best.length <= MAX_COMPRESSED_IMAGE_BYTES) {
                return best;
            }
        }
        return best;
    }

    private byte[] writeJpeg(BufferedImage image, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IOException("JPEG ImageWriter를 찾을 수 없습니다.");
        }

        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ImageOutputStream imageOutput = ImageIO.createImageOutputStream(output)) {
            writer.setOutput(imageOutput);
            ImageWriteParam params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), params);
            imageOutput.flush();
            return output.toByteArray();
        } finally {
            writer.dispose();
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

    private String extractContent(AnthropicMessagesResponse response) {
        if (response == null
                || response.content() == null
                || response.content().isEmpty()) {
            return null;
        }

        return response.content().stream()
                .filter(block -> block != null && "text".equals(block.type()))
                .map(ContentBlock::text)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse(null);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AnthropicMessagesResponse(List<ContentBlock> content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ContentBlock(String type, String text) {
    }

    private record CompressedImage(byte[] bytes) {
    }
}
