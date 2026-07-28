package com.backend.bangbangbwa.domain.favorite.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.favorite.entity.FavoriteProperty;
import com.backend.bangbangbwa.domain.favorite.repository.FavoritePropertyRepository;
import com.backend.bangbangbwa.domain.property.dto.PropertySummaryResponse;
import com.backend.bangbangbwa.domain.property.entity.Property;
import com.backend.bangbangbwa.domain.property.repository.PropertyRepository;
import com.backend.bangbangbwa.domain.user.entity.User;
import com.backend.bangbangbwa.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FavoriteService {

    private final FavoritePropertyRepository favoritePropertyRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;

    @Transactional
    public void addFavorite(Long userId, Long propertyId) {
        Property property = propertyRepository
                .findByIdAndDeletedAtIsNull(propertyId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.PROPERTY_NOT_FOUND)
                );

        if (favoritePropertyRepository
                .existsByUserIdAndPropertyId(userId, propertyId)) {
            return;
        }

        User user = userRepository.getReferenceById(userId);
        favoritePropertyRepository.save(
                FavoriteProperty.builder()
                        .user(user)
                        .property(property)
                        .build()
        );
    }

    @Transactional
    public void removeFavorite(Long userId, Long propertyId) {
        favoritePropertyRepository
                .deleteByUserIdAndPropertyId(userId, propertyId);
    }

    public Page<PropertySummaryResponse> getMyFavorites(
            Long userId,
            Pageable pageable
    ) {
        return favoritePropertyRepository
                .findFavoritedProperties(userId, pageable)
                .map(property -> PropertySummaryResponse.from(property, true));
    }
}
