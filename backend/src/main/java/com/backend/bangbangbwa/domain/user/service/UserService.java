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

    /**
     * 소셜 로그인 최초 가입 사용자 생성
     */
    @Transactional
    public User createFromOAuth(OAuthUserInfo userInfo) {
        User user = User.builder()
                .nickname(userInfo.getNickname())
                .name(userInfo.getName())
                .build();

        return userRepository.save(user);
    }

    /**
     * 내 정보 조회
     */
    public UserResponse getMyInfo(Long userId) {
        User user = getActiveUser(userId);

        List<OAuthAccount> oauthAccounts =
                oauthAccountService.findAllByUserId(userId);

        return UserResponse.of(user, oauthAccounts);
    }

    /**
     * 회원 탈퇴
     */
    @Transactional
    public void deleteMyAccount(Long userId) {
        User user = getActiveUser(userId);

        oauthAccountService.deleteAllByUserId(userId);
        user.delete();
    }

    /**
     * 중개사 인증 완료 후 권한 변경
     */
    @Transactional
    public void promoteToAgent(Long userId) {
        User user = getActiveUser(userId);
        user.promoteToAgent();
    }

    /**
     * 탈퇴하지 않은 사용자 조회
     */
    private User getActiveUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.USER_NOT_FOUND)
                );
    }
}