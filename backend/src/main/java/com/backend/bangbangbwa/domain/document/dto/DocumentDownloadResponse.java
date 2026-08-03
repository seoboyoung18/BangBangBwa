package com.backend.bangbangbwa.domain.document.dto;

import com.backend.bangbangbwa.domain.document.storage.PropertyDocumentStorage.PresignedFileUrl;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class DocumentDownloadResponse {

    private String downloadUrl;
    private LocalDateTime expiresAt;

    public static DocumentDownloadResponse from(PresignedFileUrl presigned) {
        return new DocumentDownloadResponse(
                presigned.url(),
                presigned.expiresAt()
        );
    }
}
