package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.SocialProvider;
import com.moaft.domain.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findBySocialProviderAndOauthId(SocialProvider socialProvider, String oauthId);

    boolean existsByUsername(String username);

    boolean existsBySocialProviderAndOauthId(SocialProvider socialProvider, String oauthId);

    public Optional<User> findById(Long userId);

    @Query("""
            select u from User u
            left join fetch u.profileImage
            where u.id = :userId
            """)
    Optional<User> findProfileById(@Param("userId") Long userId);

    boolean existsByProfileImageId(Long mediaAssetId);
}
