package com.backend.bangbangbwa.domain.user.entity;

public enum OAuthProvider {
    KAKAO("kakao"),
    GOOGLE("google");

    private final String value;

    OAuthProvider(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
