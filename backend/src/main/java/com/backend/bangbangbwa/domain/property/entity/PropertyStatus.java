package com.backend.bangbangbwa.domain.property.entity;

import lombok.Getter;

@Getter
public enum PropertyStatus {
    AVAILABLE("거래가능"),
    RESERVED("예약중"),
    COMPLETED("거래완료");

    private final String value;

    PropertyStatus(String value) {
        this.value = value;
    }
}
