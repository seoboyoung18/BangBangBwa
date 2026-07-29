package com.backend.bangbangbwa.domain.favorite.dto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class FavoriteResponse {

    private Boolean saved;

    public static FavoriteResponse of(boolean saved) {
        return new FavoriteResponse(saved);
    }
}
