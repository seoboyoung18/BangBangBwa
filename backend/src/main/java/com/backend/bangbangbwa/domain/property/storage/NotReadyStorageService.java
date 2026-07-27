package com.backend.bangbangbwa.domain.property.storage;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class NotReadyStorageService implements StorageService {

    @Override
    public String upload(MultipartFile file, String directory) {
        throw new CustomException(ErrorCode.STORAGE_NOT_CONFIGURED);
    }

    @Override
    public void delete(String imageUrl) {
        throw new CustomException(ErrorCode.STORAGE_NOT_CONFIGURED);
    }
}
