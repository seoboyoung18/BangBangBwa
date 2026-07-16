package com.backend.bangbangbwa.domain.user.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.oauth.dto.OAuthUserInfo;
import com.backend.bangbangbwa.domain.oauth.service.OAuthAccountService;
import com.backend.bangbangbwa.domain.user.dto.UserResponse;
import com.backend.bangbangbwa.domain.oauth.entity.OAuthAccount;
import com.backend.bangbangbwa.domain.user.entity.User;
import com.backend.bangbangbwa.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final OAuthAccountService oauthAccountService;

    @Transactional
    public User createFromOAuth(OAuthUserInfo userInfo) {
        User user = User.builder()
                .nickname(userInfo.getNickname())
                .name(userInfo.getName())
                .build();

        return userRepository.save(user);
    }

    public UserResponse getMyInfo(Long userId) {
        User user = getActiveUser(userId);

        List<OAuthAccount> oauthAccounts =
                oauthAccountService.findAllByUserId(userId);

        return UserResponse.of(user, oauthAccounts);
    }

    @Transactional
    public void deleteMyAccount(Long userId) {
        User user = getActiveUser(userId);

        oauthAccountService.deleteAllByUserId(userId);
        user.delete();
    }

    private User getActiveUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }
}
