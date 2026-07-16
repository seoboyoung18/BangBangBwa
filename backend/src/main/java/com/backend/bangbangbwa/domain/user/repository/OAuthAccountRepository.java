package com.backend.bangbangbwa.domain.user.repository;

import com.backend.bangbangbwa.domain.user.entity.OAuthAccount;
import com.backend.bangbangbwa.domain.user.entity.OAuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OAuthAccountRepository
        extends JpaRepository<OAuthAccount, Long> {

    Optional<OAuthAccount> findByProviderAndProviderId(
            OAuthProvider provider,
            String providerId
    );

    List<OAuthAccount> findAllByUserId(Long userId);

    void deleteAllByUserId(Long userId);
}
