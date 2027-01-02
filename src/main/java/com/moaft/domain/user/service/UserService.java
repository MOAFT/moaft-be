package com.moaft.domain.user.service;

import com.moaft.domain.user.dto.CreatorProfileResponse;
import com.moaft.domain.user.dto.MyProfileResponse;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserExternalLinkRepository;
import com.moaft.domain.user.repository.UserInterestRepository;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.s3.S3FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserInterestRepository userInterestRepository;
    private final UserExternalLinkRepository userExternalLinkRepository;
    private final S3FileStorage s3FileStorage;

    @Transactional(readOnly = true)
    public MyProfileResponse getMyProfile(Long userId) {
        User user = userRepository.findProfileById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        String profileImageUrl = getProfileImageUrl(user);
        var interests = userInterestRepository.findInterestsByUserId(userId);
        var externalLinks = userExternalLinkRepository.findUrlsByUserId(userId);

        return new MyProfileResponse(
                user.getId(), user.getUsername(), user.getNickname(), profileImageUrl,
                user.getBio(), interests, externalLinks, user.getIsProfilePublic());
    }

    @Transactional(readOnly = true)
    public CreatorProfileResponse getCreatorProfile(Long userId) {
        User creator = userRepository.findProfileById(userId)
                .filter(user -> Boolean.TRUE.equals(user.getIsProfilePublic()))
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        return new CreatorProfileResponse(
                creator.getId(), creator.getUsername(), creator.getNickname(),
                getProfileImageUrl(creator), creator.getBio(),
                userInterestRepository.findInterestsByUserId(userId),
                userExternalLinkRepository.findUrlsByUserId(userId));
    }

    private String getProfileImageUrl(User user) {
        var image = user.getProfileImage();
        return image == null ? null : s3FileStorage.presignGet(image.getStorageKey());
    }

    @Transactional
    public void changeProfileVisibility(Long userId, boolean isProfilePublic) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        user.changeProfileVisibility(isProfilePublic);
    }

    // 회원과 연관 데이터는 DB FK(ON DELETE CASCADE / SET NULL)로 함께 정리
    @Transactional
    public void withdraw(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        userRepository.delete(user);
    }
}
