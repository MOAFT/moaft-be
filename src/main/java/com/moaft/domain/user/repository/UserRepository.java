package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.SocialProvider;
import com.moaft.domain.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findBySocialProviderAndOauthId(SocialProvider socialProvider, String oauthId);

    boolean existsByUsername(String username);

    boolean existsBySocialProviderAndOauthId(SocialProvider socialProvider, String oauthId);
}
