package com.backend.bangbangbwa.domain.user.service;

import com.backend.bangbangbwa.domain.user.dto.OAuthUserInfo;
import com.backend.bangbangbwa.domain.user.entity.OAuthProvider;

public interface OAuthService {

    OAuthProvider provider();

    OAuthUserInfo getUserInfoByAuthorizationCode(
            String authorizationCode
    );
}