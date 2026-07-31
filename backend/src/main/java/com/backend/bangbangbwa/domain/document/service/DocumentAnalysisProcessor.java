package com.backend.bangbangbwa.domain.document.service;

import com.backend.bangbangbwa.domain.document.client.DocumentAnalysisClient;
import com.backend.bangbangbwa.domain.document.client.DocumentAnalysisClient.AnalysisResult;
import com.backend.bangbangbwa.domain.document.client.DocumentAnalysisClient.DocumentContext;
import com.backend.bangbangbwa.domain.document.entity.Document;
import com.backend.bangbangbwa.domain.document.entity.DocumentAnalysis;
import com.backend.bangbangbwa.domain.document.entity.DocumentType;
import com.backend.bangbangbwa.domain.document.repository.DocumentAnalysisRepository;
import com.backend.bangbangbwa.domain.document.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 업로드된 서류를 AI로 분석해 결과를 저장하는 백그라운드 처리기.
 * 이벤트 리스너(@Async)에서 호출되며, 성공/실패에 따라 document 상태를 갱신한다.
 */
@Service
@RequiredArgsConstructor
public class DocumentAnalysisProcessor {

    private final DocumentRepository documentRepository;
    private final DocumentAnalysisRepository documentAnalysisRepository;
    private final DocumentAnalysisClient analysisClient;

    @Transactional
    public void process(
            Long documentId,
            byte[] pdfBytes,
            DocumentType documentType,
            String address
    ) {
        Document document = documentRepository.findById(documentId).orElse(null);
        if (document == null) {
            return;
        }

        // 재분석 대비: 기존 분석 결과 제거 후 새로 저장
        documentAnalysisRepository.deleteByDocumentId(documentId);
        documentAnalysisRepository.flush();

        try {
            AnalysisResult result = analysisClient.analyze(
                    pdfBytes,
                    documentType,
                    new DocumentContext(address)
            );

            documentAnalysisRepository.save(
                    DocumentAnalysis.builder()
                            .document(document)
                            .riskLevel(result.riskLevel())
                            .summary(result.summary())
                            .resultJson(result.resultJson())
                            .build()
            );
            document.markCompleted();
        } catch (RuntimeException exception) {
            document.markFailed();
        }
    }
}
