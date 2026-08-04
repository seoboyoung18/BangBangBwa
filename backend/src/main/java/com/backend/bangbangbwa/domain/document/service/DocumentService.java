package com.backend.bangbangbwa.domain.document.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.document.dto.DocumentResponse;
import com.backend.bangbangbwa.domain.document.dto.DocumentSummaryResponse;
import com.backend.bangbangbwa.domain.document.entity.Document;
import com.backend.bangbangbwa.domain.document.entity.DocumentAnalysis;
import com.backend.bangbangbwa.domain.document.entity.DocumentType;
import com.backend.bangbangbwa.domain.document.event.DocumentUploadedEvent;
import com.backend.bangbangbwa.domain.document.repository.DocumentAnalysisRepository;
import com.backend.bangbangbwa.domain.document.repository.DocumentRepository;
import com.backend.bangbangbwa.domain.document.storage.PropertyDocumentStorage;
import com.backend.bangbangbwa.domain.document.storage.PropertyDocumentStorage.StoredFile;
import com.backend.bangbangbwa.domain.property.entity.Property;
import com.backend.bangbangbwa.domain.property.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentService {

    private static final long MAX_DOCUMENT_SIZE = 5L * 1024 * 1024;
    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final DocumentRepository documentRepository;
    private final DocumentAnalysisRepository documentAnalysisRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyDocumentStorage documentStorage;
    private final DocumentPdfGenerator documentPdfGenerator;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public DocumentResponse register(
            Long propertyId,
            Long userId,
            String documentType,
            MultipartFile file
    ) {
        Property property = getOwnedProperty(propertyId, userId);
        DocumentType type = DocumentType.from(documentType);
        validatePdf(file);
        byte[] pdfBytes = readBytes(file);

        StoredFile stored = documentStorage.upload(propertyId, file);
        try {
            Document document = documentRepository.save(
                    Document.builder()
                            .property(property)
                            .documentType(type)
                            .fileKey(stored.fileKey())
                            .build()
            );
            publishAnalysis(document, pdfBytes, property);
            return DocumentResponse.from(document);
        } catch (RuntimeException exception) {
            documentStorage.delete(stored.fileKey());
            throw exception;
        }
    }

    @Transactional
    public DocumentResponse replace(
            Long propertyId,
            Long userId,
            Long documentId,
            MultipartFile file
    ) {
        Property property = getOwnedProperty(propertyId, userId);
        Document document = getDocument(documentId, propertyId);
        validatePdf(file);
        byte[] pdfBytes = readBytes(file);

        String oldFileKey = document.getFileKey();
        StoredFile stored = documentStorage.upload(propertyId, file);
        try {
            document.reupload(stored.fileKey());
            publishAnalysis(document, pdfBytes, property);
        } catch (RuntimeException exception) {
            documentStorage.delete(stored.fileKey());
            throw exception;
        }

        if (!oldFileKey.equals(stored.fileKey())) {
            documentStorage.delete(oldFileKey);
        }
        return DocumentResponse.from(document);
    }

    @Transactional
    public void delete(Long propertyId, Long userId, Long documentId) {
        getOwnedProperty(propertyId, userId);
        Document document = getDocument(documentId, propertyId);

        String fileKey = document.getFileKey();
        documentAnalysisRepository.deleteByDocumentId(documentId);
        documentRepository.delete(document);
        documentStorage.delete(fileKey);
    }

    public List<DocumentSummaryResponse> getDocuments(Long propertyId) {
        validateProperty(propertyId);

        List<Document> documents =
                documentRepository.findByPropertyIdOrderByCreatedAtAsc(propertyId);
        if (documents.isEmpty()) {
            return List.of();
        }

        List<Long> documentIds = documents.stream()
                .map(Document::getId)
                .toList();
        Map<Long, DocumentAnalysis> analysisByDocumentId =
                documentAnalysisRepository.findByDocumentIdIn(documentIds).stream()
                        .collect(Collectors.toMap(
                                analysis -> analysis.getDocument().getId(),
                                analysis -> analysis
                        ));

        return documents.stream()
                .map(document -> DocumentSummaryResponse.from(
                        document,
                        analysisByDocumentId.get(document.getId())
                ))
                .toList();
    }

    public DocumentPdfContent download(Long propertyId, Long documentId) {
        Document document = getDocument(documentId, propertyId);
        if (!document.isCompleted()) {
            throw new CustomException(ErrorCode.DOCUMENT_NOT_READY);
        }

        DocumentAnalysis analysis = documentAnalysisRepository
                .findByDocumentId(documentId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.DOCUMENT_NOT_READY)
                );

        byte[] pdf = documentPdfGenerator.generate(
                document.getId(),
                document.getDocumentType().getValue(),
                analysis.getRiskLevel().getValue(),
                analysis.getSummary(),
                analysis.getResultJson()
        );

        String fileName = "서류분석_" + document.getDocumentType().getValue()
                + "_" + document.getId() + ".pdf";
        return new DocumentPdfContent(fileName, pdf);
    }

    public record DocumentPdfContent(String fileName, byte[] content) {
    }

    private void publishAnalysis(
            Document document,
            byte[] pdfBytes,
            Property property
    ) {
        eventPublisher.publishEvent(new DocumentUploadedEvent(
                document.getId(),
                pdfBytes,
                document.getDocumentType(),
                resolveAddress(property)
        ));
    }

    private String resolveAddress(Property property) {
        if (StringUtils.hasText(property.getRoadAddress())) {
            return property.getRoadAddress();
        }
        String sigungu = property.getSigungu() != null ? property.getSigungu() : "";
        String dong = property.getDong() != null ? property.getDong() : "";
        return (sigungu + " " + dong).trim();
    }

    private Property getOwnedProperty(Long propertyId, Long userId) {
        Property property = propertyRepository
                .findByIdAndDeletedAtIsNull(propertyId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.PROPERTY_NOT_FOUND)
                );
        if (!property.getRegistrant().getId().equals(userId)) {
            throw new CustomException(ErrorCode.PROPERTY_ACCESS_DENIED);
        }
        return property;
    }

    private void validateProperty(Long propertyId) {
        if (propertyRepository.findByIdAndDeletedAtIsNull(propertyId).isEmpty()) {
            throw new CustomException(ErrorCode.PROPERTY_NOT_FOUND);
        }
    }

    private Document getDocument(Long documentId, Long propertyId) {
        return documentRepository
                .findByIdAndPropertyId(documentId, propertyId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.DOCUMENT_NOT_FOUND)
                );
    }

    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CustomException(ErrorCode.EMPTY_FILE);
        }
        if (file.getSize() > MAX_DOCUMENT_SIZE) {
            throw new CustomException(ErrorCode.DOCUMENT_FILE_SIZE_EXCEEDED);
        }
        if (!PDF_CONTENT_TYPE.equals(file.getContentType())) {
            throw new CustomException(ErrorCode.UNSUPPORTED_DOCUMENT_FILE_TYPE);
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new CustomException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }
}
