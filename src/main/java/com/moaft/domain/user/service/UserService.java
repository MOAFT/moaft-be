package com.moaft.domain.user.service;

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

        var profileImage = user.getProfileImage();
        String profileImageUrl = profileImage == null ? null : s3FileStorage.presignGet(profileImage.getStorageKey());
        var interests = userInterestRepository.findInterestsByUserId(userId);
        var externalLinks = userExternalLinkRepository.findUrlsByUserId(userId);

        return new MyProfileResponse(
                user.getId(), user.getUsername(), user.getNickname(), profileImageUrl,
                user.getBio(), interests, externalLinks, user.getIsProfilePublic());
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
