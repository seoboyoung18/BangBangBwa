package com.backend.bangbangbwa.domain.user.dto;

import com.backend.bangbangbwa.domain.user.entity.OAuthAccount;
import com.backend.bangbangbwa.domain.user.entity.User;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class UserResponse {

    private Long userId;
    private String nickname;
    private String name;
    private LocalDate birth;
    private String phone;
    private String provider;
    private String email;
    private String profileImage;

    public static UserResponse of(
            User user,
            OAuthAccount oauthAccount
    ) {
        return new UserResponse(
                user.getId(),
                user.getNickname(),
                user.getName(),
                user.getBirth(),
                user.getPhone(),
                oauthAccount.getProvider().getValue(),
                oauthAccount.getEmail(),
                oauthAccount.getProfileImage()
        );
    }
}
