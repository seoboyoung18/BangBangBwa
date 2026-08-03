package com.backend.bangbangbwa.domain.report.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.property.storage.StorageService;
import com.backend.bangbangbwa.domain.report.dto.CaptureResponse;
import com.backend.bangbangbwa.domain.report.dto.DefectResponse;
import com.backend.bangbangbwa.domain.report.dto.ReportDetailResponse;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 리포트 상세 데이터를 HTML로 렌더링한 뒤 PDF 바이트로 변환합니다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportPdfGenerator {

    private static final String FONT_PATH = "fonts/NanumGothic-Regular.ttf";
    private static final String FONT_FAMILY = "ReportFont";

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final StorageService storageService;

    public byte[] generate(
            ReportDetailResponse detail,
            String propertyTitle
    ) {
        String html = buildHtml(detail, propertyTitle);

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            registerKoreanFont(builder);
            builder.withHtmlContent(html, null);
            builder.toStream(outputStream);
            builder.run();

            return outputStream.toByteArray();
        } catch (Exception exception) {
            log.error(
                    "리포트 PDF 생성에 실패했습니다. reportId={}",
                    detail.getReportId(),
                    exception
            );
            throw new CustomException(ErrorCode.PDF_GENERATION_FAILED);
        }
    }

    private void registerKoreanFont(PdfRendererBuilder builder) {
        ClassPathResource fontResource = new ClassPathResource(FONT_PATH);

        if (!fontResource.exists()) {
            log.warn(
                    "한글 폰트({})를 찾을 수 없어 기본 폰트로 렌더링합니다.",
                    FONT_PATH
            );
            return;
        }

        builder.useFont(
                () -> {
                    try {
                        return fontResource.getInputStream();
                    } catch (Exception exception) {
                        throw new CustomException(
                                ErrorCode.PDF_GENERATION_FAILED
                        );
                    }
                },
                FONT_FAMILY
        );
    }

    private String buildHtml(
            ReportDetailResponse detail,
            String propertyTitle
    ) {
        StringBuilder body = new StringBuilder();

        body.append("<h1>매물 리포트</h1>");
        body.append("<div class=\"meta\">");
        body.append(row("리포트 번호", String.valueOf(detail.getReportId())));
        body.append(row("매물", nullToDash(propertyTitle)));
        body.append(row("매물 번호", String.valueOf(detail.getPropertyId())));
        body.append(row(
                "생성 일시",
                detail.getCreatedAt() == null
                        ? "-"
                        : detail.getCreatedAt().format(DATE_TIME_FORMATTER)
        ));
        body.append("</div>");

        appendSummary(body, detail);
        appendChecklist(body, detail);
        appendCaptures(body, detail.getCaptures());

        return """
                <html>
                <head>
                <style>
                @page { size: A4; margin: 24px; }
                body { font-family: "%s", sans-serif; font-size: 12px; color: #222; }
                h1 { font-size: 20px; }
                h2 { font-size: 15px; border-bottom: 1px solid #ccc; padding-bottom: 4px; margin-top: 20px; }
                h3 { font-size: 13px; margin-top: 12px; }
                .meta div { margin: 2px 0; }
                .label { display: inline-block; width: 90px; color: #666; }
                table { width: 100%%; border-collapse: collapse; margin-top: 6px; }
                th, td { border: 1px solid #ddd; padding: 5px; text-align: left; vertical-align: top; }
                th { background: #f5f5f5; }
                .url { font-size: 10px; color: #2a5db0; word-break: break-all; }
                img.capture { max-width: 480px; max-height: 360px; margin-top: 6px; border: 1px solid #ddd; }
                .summary { background: #f0f5ff; border: 1px solid #d6e0ff; padding: 10px; line-height: 1.6; }
                .empty { color: #999; }
                </style>
                </head>
                <body>%s</body>
                </html>
                """.formatted(FONT_FAMILY, body);
    }

    private void appendSummary(
            StringBuilder body,
            ReportDetailResponse detail
    ) {
        body.append("<h2>AI 총평</h2>");

        if (!hasText(detail.getSummary())) {
            body.append("<p class=\"empty\">총평이 아직 생성되지 않았습니다.</p>");
            return;
        }

        body.append("<p class=\"summary\">")
                .append(escape(detail.getSummary()).replace("\n", "<br/>"))
                .append("</p>");
    }

    private void appendChecklist(
            StringBuilder body,
            ReportDetailResponse detail
    ) {
        body.append("<h2>체크리스트</h2>");

        if (detail.getChecklist() == null
                || detail.getChecklist().getItems() == null
                || detail.getChecklist().getItems().isEmpty()) {
            body.append("<p class=\"empty\">체크리스트 항목이 없습니다.</p>");
            return;
        }

        body.append("<table>");
        body.append("<tr><th>내용</th><th>상태</th><th>메모</th></tr>");

        detail.getChecklist().getItems().forEach(item -> {
            body.append("<tr>");
            body.append("<td>").append(escape(item.getContent())).append("</td>");
            body.append("<td>")
                    .append(item.getStatus() == null
                            ? "-"
                            : escape(item.getStatus().name()))
                    .append("</td>");
            body.append("<td>").append(escape(nullToDash(item.getMemo()))).append("</td>");
            body.append("</tr>");
        });

        body.append("</table>");
    }

    private void appendCaptures(
            StringBuilder body,
            List<CaptureResponse> captures
    ) {
        body.append("<h2>캡쳐 및 하자 분석</h2>");

        if (captures == null || captures.isEmpty()) {
            body.append("<p class=\"empty\">캡쳐 이미지가 없습니다.</p>");
            return;
        }

        int index = 1;
        for (CaptureResponse capture : captures) {
            body.append("<h3>캡쳐 #").append(index++).append("</h3>");
            appendCaptureImage(body, capture.getImageUrl());
            appendDefects(body, capture.getDefects());
        }
    }

    /**
     * 캡쳐 이미지를 private 스토리지에서 내려받아 base64 data URI로 임베딩합니다.
     * 불러오지 못하면 원본 URL 텍스트로 대체해 PDF 생성 자체는 계속 진행합니다.
     */
    private void appendCaptureImage(StringBuilder body, String imageUrl) {
        if (!hasText(imageUrl)) {
            body.append("<p class=\"empty\">이미지가 없습니다.</p>");
            return;
        }

        try {
            String dataUri = storageService.download(imageUrl).toDataUri();
            body.append("<img class=\"capture\" src=\"")
                    .append(dataUri)
                    .append("\"/>");
        } catch (Exception exception) {
            log.warn(
                    "PDF에 캡쳐 이미지를 넣지 못해 URL로 대체합니다. imageUrl={}",
                    imageUrl,
                    exception
            );
            body.append("<div class=\"url\">")
                    .append(escape(imageUrl))
                    .append("</div>");
        }
    }

    private void appendDefects(
            StringBuilder body,
            List<DefectResponse> defects
    ) {
        if (defects == null || defects.isEmpty()) {
            body.append("<p class=\"empty\">감지된 하자가 없습니다.</p>");
            return;
        }

        body.append("<table>");
        body.append("<tr><th>유형</th><th>신뢰도</th><th>설명</th><th>상태</th></tr>");

        defects.forEach(defect -> {
            body.append("<tr>");
            body.append("<td>").append(escape(nullToDash(defect.getType()))).append("</td>");
            body.append("<td>")
                    .append(defect.getConfidence() == null
                            ? "-"
                            : String.format("%.2f", defect.getConfidence()))
                    .append("</td>");
            body.append("<td>").append(escape(nullToDash(defect.getDescription()))).append("</td>");
            body.append("<td>").append(escape(nullToDash(defect.getStatus()))).append("</td>");
            body.append("</tr>");
        });

        body.append("</table>");
    }

    private String row(String label, String value) {
        return "<div><span class=\"label\">"
                + escape(label)
                + "</span>"
                + escape(value)
                + "</div>";
    }

    private String nullToDash(String value) {
        return (value == null || value.isBlank()) ? "-" : value;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
