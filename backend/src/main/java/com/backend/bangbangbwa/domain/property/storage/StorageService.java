package com.backend.bangbangbwa.domain.property.storage;

import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

public interface StorageService {

    String upload(MultipartFile file, String directory);

    void delete(String imageUrl);

    /**
     * 저장된 이미지 URL에 대해 조회용 presigned URL을 발급합니다.
     * 버킷이 비공개인 경우 이 URL로만 이미지를 열람할 수 있습니다.
     */
    String createPresignedGetUrl(String imageUrl, Duration duration);
}
