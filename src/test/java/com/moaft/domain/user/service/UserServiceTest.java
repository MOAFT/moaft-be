package com.moaft.domain.user.service;

import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.user.dto.CreatorProfileResponse;
import com.moaft.domain.user.dto.MyProfileResponse;
import com.moaft.domain.user.entity.Interest;
import com.moaft.domain.user.entity.SocialProvider;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserExternalLinkRepository;
import com.moaft.domain.user.repository.UserInterestRepository;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.s3.S3FileStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    UserRepository userRepository;
    @Mock
    UserInterestRepository userInterestRepository;
    @Mock
    UserExternalLinkRepository userExternalLinkRepository;
    @Mock
    S3FileStorage s3FileStorage;
    @InjectMocks
    UserService userService;

    @Nested
    @DisplayName("제작자 프로필 조회")
    class GetCreatorProfile {

        private User givenCreator(boolean isPublic) {
            User creator = mock(User.class);
            when(userRepository.findProfileById(1L)).thenReturn(Optional.of(creator));
            when(creator.getIsProfilePublic()).thenReturn(isPublic);
            return creator;
        }

        @Test
        @DisplayName("공개 제작자의 기본 정보, 관심 분야, 외부 링크를 반환한다")
        void returnsPublicProfile() {
            User creator = givenCreator(true);
            when(creator.getId()).thenReturn(1L);
            when(creator.getUsername()).thenReturn("creator44");
            when(creator.getNickname()).thenReturn("제작자");
            when(creator.getBio()).thenReturn("디자이너");
            var interests = List.of(Interest.BRANDING, Interest.UI_UX_DESIGN);
            var links = List.of("https://example.com/portfolio");
            when(userInterestRepository.findInterestsByUserId(1L)).thenReturn(interests);
            when(userExternalLinkRepository.findUrlsByUserId(1L)).thenReturn(links);

            assertThat(userService.getCreatorProfile(1L)).isEqualTo(new CreatorProfileResponse(
                    1L, "creator44", "제작자", null, "디자이너", interests, links));
        }

        @Test
        @DisplayName("제작자 이미지의 저장 키로 발급한 서명 URL을 반환한다")
        void returnsSignedImageUrl() {
            User creator = givenCreator(true);
            MediaAsset image = mock(MediaAsset.class);
            when(creator.getProfileImage()).thenReturn(image);
            when(image.getStorageKey()).thenReturn("profiles/creator.png");
            when(s3FileStorage.presignGet("profiles/creator.png")).thenReturn("https://example.com/creator.png");

            assertThat(userService.getCreatorProfile(1L).profileImageUrl())
                    .isEqualTo("https://example.com/creator.png");
            verify(s3FileStorage).presignGet("profiles/creator.png");
        }

        @Test
        @DisplayName("이미지가 없으면 S3를 호출하지 않고 미등록 항목은 빈 목록으로 반환한다")
        void returnsProfileWithoutOptionalFields() {
            givenCreator(true);

            var profile = userService.getCreatorProfile(1L);

            assertThat(profile.profileImageUrl()).isNull();
            assertThat(profile.bio()).isNull();
            assertThat(profile.interests()).isEmpty();
            assertThat(profile.externalLinks()).isEmpty();
            verifyNoInteractions(s3FileStorage);
        }

        @Test
        @DisplayName("비공개 제작자는 추가 조회 없이 USER_NOT_FOUND로 처리한다")
        void rejectsPrivateCreator() {
            givenCreator(false);
            assertNotFoundWithoutDetails();
        }

        @Test
        @DisplayName("존재하지 않는 제작자는 추가 조회 없이 USER_NOT_FOUND로 처리한다")
        void rejectsMissingCreator() {
            when(userRepository.findProfileById(1L)).thenReturn(Optional.empty());
            assertNotFoundWithoutDetails();
        }

        private void assertNotFoundWithoutDetails() {
            assertThatThrownBy(() -> userService.getCreatorProfile(1L))
                    .isInstanceOfSatisfying(BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
            verifyNoInteractions(userInterestRepository, userExternalLinkRepository, s3FileStorage);
        }
    }

    @Nested
    @DisplayName("프로필 공개 설정")
    class ChangeProfileVisibility {

        @ParameterizedTest
        @CsvSource({"true, false", "false, true", "true, true", "false, false"})
        void appliesRequestedVisibility(boolean initial, boolean target) {
            User user = User.create("profile42", "작업자", SocialProvider.GOOGLE, "profile42");
            user.changeProfileVisibility(initial);
            when(userRepository.findById(1L)).thenReturn(Optional.of(user));

            userService.changeProfileVisibility(1L, target);

            assertThat(user.getIsProfilePublic()).isEqualTo(target);
        }

        @Test
        void rejectsMissingMember() {
            when(userRepository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.changeProfileVisibility(1L, false))
                    .isInstanceOfSatisfying(BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("내 프로필 조회")
    class GetMyProfile {

        @Test
        @DisplayName("비공개 프로필도 본인의 기본 정보, 관심 분야, 외부 링크를 반환한다")
        void returnsPrivateProfile() {
            User user = mock(User.class);
            when(userRepository.findProfileById(1L)).thenReturn(Optional.of(user));
            when(user.getId()).thenReturn(1L);
            when(user.getUsername()).thenReturn("moaft");
            when(user.getNickname()).thenReturn("작업자");
            when(user.getBio()).thenReturn("디자이너");
            when(user.getIsProfilePublic()).thenReturn(false);
            var interests = List.of(Interest.BRANDING, Interest.UI_UX_DESIGN);
            var links = List.of("https://example.com/portfolio", "https://example.com/blog");
            when(userInterestRepository.findInterestsByUserId(1L)).thenReturn(interests);
            when(userExternalLinkRepository.findUrlsByUserId(1L)).thenReturn(links);

            assertThat(userService.getMyProfile(1L)).isEqualTo(new MyProfileResponse(
                    1L, "moaft", "작업자", null, "디자이너", interests, links, false));
        }

        @Test
        @DisplayName("등록된 프로필 이미지의 저장 키로 서명 URL을 발급한다")
        void returnsSignedProfileImageUrl() {
            User user = mock(User.class);
            MediaAsset image = mock(MediaAsset.class);
            when(userRepository.findProfileById(1L)).thenReturn(Optional.of(user));
            when(user.getProfileImage()).thenReturn(image);
            when(image.getStorageKey()).thenReturn("profiles/me.png");
            when(s3FileStorage.presignGet("profiles/me.png")).thenReturn("https://example.com/me.png");

            assertThat(userService.getMyProfile(1L).profileImageUrl()).isEqualTo("https://example.com/me.png");
            verify(s3FileStorage).presignGet("profiles/me.png");
        }

        @Test
        @DisplayName("이미지가 없으면 S3를 호출하지 않고 미등록 항목은 빈 목록으로 반환한다")
        void returnsProfileWithoutOptionalFields() {
            when(userRepository.findProfileById(1L)).thenReturn(Optional.of(mock(User.class)));

            MyProfileResponse profile = userService.getMyProfile(1L);

            assertThat(profile.profileImageUrl()).isNull();
            assertThat(profile.bio()).isNull();
            assertThat(profile.interests()).isEmpty();
            assertThat(profile.externalLinks()).isEmpty();
            verifyNoInteractions(s3FileStorage);
        }

        @Test
        @DisplayName("회원이 없으면 추가 조회 없이 USER_NOT_FOUND 예외를 던진다")
        void rejectsMissingUserBeforeLoadingProfileDetails() {
            when(userRepository.findProfileById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.getMyProfile(1L))
                    .isInstanceOfSatisfying(BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
            verifyNoInteractions(userInterestRepository, userExternalLinkRepository, s3FileStorage);
        }
    }

    @Nested
    @DisplayName("회원 탈퇴")
    class Withdraw {

        @Test
        @DisplayName("회원 삭제(연관 데이터는 DB FK가 정리)")
        void success() {
            User user = mock(User.class);
            when(userRepository.findById(1L)).thenReturn(Optional.of(user));

            userService.withdraw(1L);

            verify(userRepository).delete(user);

        }

        @Test
        @DisplayName("탈퇴한 회원 U001")
        void notFound() {
            when(userRepository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.withdraw(1L))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(ErrorCode.USER_NOT_FOUND);
            verify(userRepository, never()).delete(any());
        }

    }
}
