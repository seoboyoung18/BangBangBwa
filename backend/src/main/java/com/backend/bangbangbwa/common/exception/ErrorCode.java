package com.backend.bangbangbwa.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // User
    USER_NOT_FOUND(404, "사용자를 찾을 수 없습니다."),
    USER_ALREADY_DELETED(400, "이미 탈퇴한 회원입니다."),

    // OAuth
    INVALID_SOCIAL_TOKEN(401, "유효하지 않은 소셜 로그인 토큰입니다."),
    OAUTH_ACCOUNT_NOT_FOUND(404, "소셜 계정을 찾을 수 없습니다."),

    // JWT
    INVALID_ACCESS_TOKEN(401, "유효하지 않은 Access Token입니다."),
    EXPIRED_ACCESS_TOKEN(401, "Access Token이 만료되었습니다."),
    UNAUTHORIZED(401, "인증이 필요합니다."),

    // Property
    PROPERTY_NOT_FOUND(404, "매물을 찾을 수 없습니다."),
    PROPERTY_ACCESS_DENIED(403, "해당 매물에 대한 권한이 없습니다."),
    INVALID_TRANSACTION_TYPE(400, "유효하지 않은 거래 유형입니다."),
    INVALID_ROOM_TYPE(400, "유효하지 않은 방 종류입니다."),
    MONTHLY_RENT_REQUIRED(400, "월세는 필수입니다."),

    // Common
    INVALID_REQUEST(400, "잘못된 요청입니다."),
    INTERNAL_SERVER_ERROR(500, "서버 내부 오류가 발생했습니다.");

    private final int status;
    private final String message;
}