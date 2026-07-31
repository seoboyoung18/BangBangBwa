package com.backend.bangbangbwa.domain.document.event;

import com.backend.bangbangbwa.domain.document.entity.DocumentType;

public record DocumentUploadedEvent(
        Long documentId,
        byte[] pdfBytes,
        DocumentType documentType,
        String address
) {
}
