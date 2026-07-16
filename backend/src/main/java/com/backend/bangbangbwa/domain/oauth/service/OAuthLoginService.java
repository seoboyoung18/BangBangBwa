package com.backend.bangbangbwa.domain.oauth.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.user.dto.LoginResult;
import com.backend.bangbangbwa.domain.oauth.dto.OAuthUserInfo;
import com.backend.bangbangbwa.domain.oauth.entity.OAuthAccount;
import com.backend.bangbangbwa.domain.oauth.entity.OAuthProvider;
import com.backend.bangbangbwa.domain.user.entity.User;
import com.backend.bangbangbwa.domain.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OAuthLoginService {

    private final OAuthServiceProvider oauthServiceProvider;
    private final UserService userService;
    private final OAuthAccountService oauthAccountService;

    @Transactional
    public LoginResult login(
            OAuthProvider provider,
            String authorizationCode
    ) {
        OAuthService oauthService =
                oauthServiceProvider.get(provider);

        OAuthUserInfo userInfo =
                oauthService.getUserInfoByAuthorizationCode(
                        authorizationCode
                );

        Optional<OAuthAccount> optionalOAuthAccount =
                oauthAccountService.findByProviderAndProviderId(
                        provider,
                        userInfo.getProviderId()
                );

        if (optionalOAuthAccount.isEmpty()) {
            User user =
                    userService.createFromOAuth(userInfo);

            oauthAccountService.register(
                    user,
                    provider,
                    userInfo
            );

            return LoginResult.of(user, true);
        }

        OAuthAccount oauthAccount =
                optionalOAuthAccount.get();

        User user = oauthAccount.getUser();

        if (user.isDeleted()) {
            throw new CustomException(
                    ErrorCode.USER_ALREADY_DELETED
            );
        }

        oauthAccountService.updateProfile(
                oauthAccount,
                userInfo
        );

        return LoginResult.of(user, false);
    }
}