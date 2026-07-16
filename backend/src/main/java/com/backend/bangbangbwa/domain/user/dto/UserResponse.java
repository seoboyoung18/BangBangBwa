package com.backend.bangbangbwa.domain.user.dto;

import com.backend.bangbangbwa.domain.user.entity.OAuthAccount;
import com.backend.bangbangbwa.domain.user.entity.User;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import java.time.LocalDate;
import java.util.List;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class UserResponse {

    private Long userId;
    private String nickname;
    private String name;
    private LocalDate birth;
    private String phone;
    private List<OAuthAccountResponse> oauthAccounts;

    public static UserResponse of(
            User user,
            List<OAuthAccount> oauthAccounts
    ) {
        List<OAuthAccountResponse> accountResponses =
                oauthAccounts.stream()
                        .map(OAuthAccountResponse::from)
                        .toList();

        return new UserResponse(
                user.getId(),
                user.getNickname(),
                user.getName(),
                user.getBirth(),
                user.getPhone(),
                accountResponses
        );
    }
}