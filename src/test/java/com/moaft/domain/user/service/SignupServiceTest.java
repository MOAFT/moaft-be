package com.moaft.domain.user.service;

import com.moaft.domain.user.dto.SignupRequest;
import com.moaft.domain.user.entity.Interest;
import com.moaft.domain.user.entity.PolicyDocument;
import com.moaft.domain.user.entity.SocialProvider;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.entity.UserInterest;
import com.moaft.domain.user.entity.UserPolicyDocument;
import com.moaft.domain.user.repository.PolicyDocumentRepository;
import com.moaft.domain.user.repository.UserInterestRepository;
import com.moaft.domain.user.repository.UserPolicyDocumentRepository;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.security.jwt.JwtProvider;
import com.moaft.global.security.jwt.SignupTokenClaims;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // 공통 준비(setUp)를 모든 테스트가 다 쓰지는 않음
class SignupServiceTest {

    @Mock JwtProvider jwtProvider;
    @Mock AuthService authService;
    @Mock UserRepository userRepository;
    @Mock UserInterestRepository userInterestRepository;
    @Mock PolicyDocumentRepository policyDocumentRepository;
    @Mock UserPolicyDocumentRepository userPolicyDocumentRepository;
    @InjectMocks SignupService signupService;

    private static final String SIGNUP_TOKEN = "signup-token";
    private static final String BAD_TOKEN = "bad-token";
    private static final SignupTokenClaims CLAIMS = new SignupTokenClaims(SocialProvider.KAKAO, "12345");
    private static final List<Long> REQUIRED_IDS = List.of(1L, 2L);

    private PolicyDocument service;   // 필수
    private PolicyDocument privacy;   // 필수
    private PolicyDocument marketing; // 선택
    private User savedUser;

    @BeforeEach
    void setUp() {
        service = policy(1L, true);
        privacy = policy(2L, true);
        marketing = policy(3L, false);
        savedUser = mock(User.class);
        when(savedUser.getId()).thenReturn(10L);

        when(jwtProvider.parseSignupToken(SIGNUP_TOKEN)).thenReturn(CLAIMS);
        // 없음·만료·위조는 JwtProvider가 모두 A015로 던진다 (JwtProviderTest에서 검증)
        for (String bad : new String[]{BAD_TOKEN, null, " "}) {
            when(jwtProvider.parseSignupToken(bad)).thenThrow(new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN));
        }
        when(policyDocumentRepository.findLatestOfEachType()).thenReturn(List.of(service, privacy, marketing));
        when(userRepository.saveAndFlush(any(User.class))).thenReturn(savedUser);
        when(authService.issueTokens(savedUser)).thenReturn(new TokenPair("access", "refresh"));
    }

    private PolicyDocument policy(Long id, boolean required) {
        PolicyDocument document = mock(PolicyDocument.class);
        when(document.getId()).thenReturn(id);
        when(document.getIsRequired()).thenReturn(required);
        return document;
    }

    private SignupRequest request(String nickname, List<Interest> interests, List<Long> agreed) {
        return new SignupRequest("moaft_1", nickname, interests, agreed);
    }

    private SignupRequest validRequest() {
        return request("모아프트", null, REQUIRED_IDS);
    }

    private void assertErrorCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    // 실제 DB처럼 "어떤 UNIQUE 제약을 어겼는지" 이름이 담긴 예외를 만든다
    private DataIntegrityViolationException uniqueViolation(String constraintName) {
        ConstraintViolationException cause =
                new ConstraintViolationException("duplicate", new SQLException("duplicate"), constraintName);
        return new DataIntegrityViolationException("duplicate", cause);
    }

    @Nested
    @DisplayName("회원가입")
    class Signup {

        @Test
        @DisplayName("성공: 회원 → 약관 동의 → 관심 분야 순으로 저장하고 토큰을 발급한다")
        @SuppressWarnings("unchecked")
        void success() {
            TokenPair result = signupService.signup(SIGNUP_TOKEN,
                    request("  모아프트  ", List.of(Interest.BRANDING, Interest.GAME), REQUIRED_IDS));

            assertThat(result.accessToken()).isEqualTo("access");

            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).saveAndFlush(userCaptor.capture());
            User created = userCaptor.getValue();
            assertThat(created.getUsername()).isEqualTo("moaft_1");
            assertThat(created.getNickname()).isEqualTo("모아프트"); // 앞뒤 공백 제거
            assertThat(created.getSocialProvider()).isEqualTo(SocialProvider.KAKAO);
            assertThat(created.getOauthId()).isEqualTo("12345");

            ArgumentCaptor<List<UserPolicyDocument>> policyCaptor = ArgumentCaptor.forClass(List.class);
            ArgumentCaptor<List<UserInterest>> interestCaptor = ArgumentCaptor.forClass(List.class);
            InOrder order = inOrder(userRepository, userPolicyDocumentRepository, userInterestRepository, authService);
            order.verify(userRepository).saveAndFlush(any(User.class));
            order.verify(userPolicyDocumentRepository).saveAll(policyCaptor.capture());
            order.verify(userInterestRepository).saveAll(interestCaptor.capture());
            order.verify(authService).issueTokens(savedUser);

            assertThat(policyCaptor.getValue())
                    .extracting(UserPolicyDocument::getPolicyDocument)
                    .containsExactly(service, privacy); // 동의한 약관만 저장
            assertThat(policyCaptor.getValue()).allMatch(UserPolicyDocument::getIsAgreed);
            assertThat(interestCaptor.getValue())
                    .extracting(ui -> ui.getId().getInterest())
                    .containsExactly(Interest.BRANDING, Interest.GAME);
        }

        @Test
        @DisplayName("관심 분야는 생략하거나 빈 배열이어도 된다")
        @SuppressWarnings("unchecked")
        void interestsOptional() {
            signupService.signup(SIGNUP_TOKEN, request("모아프트", null, REQUIRED_IDS));
            signupService.signup(SIGNUP_TOKEN, request("모아프트", List.of(), REQUIRED_IDS));

            ArgumentCaptor<List<UserInterest>> captor = ArgumentCaptor.forClass(List.class);
            verify(userInterestRepository, times(2)).saveAll(captor.capture());
            assertThat(captor.getAllValues()).allMatch(List::isEmpty);
        }

        @Test
        @DisplayName("관심 분야 중복은 제거하고 센다 (중복 포함 6개 → 5개로 통과)")
        @SuppressWarnings("unchecked")
        void interestsDeduplicated() {
            List<Interest> withDuplicate = List.of(Interest.BRANDING, Interest.BRANDING, Interest.GAME,
                    Interest.TRAVEL, Interest.FASHION, Interest.EDUCATION);

            signupService.signup(SIGNUP_TOKEN, request("모아프트", withDuplicate, REQUIRED_IDS));

            ArgumentCaptor<List<UserInterest>> captor = ArgumentCaptor.forClass(List.class);
            verify(userInterestRepository).saveAll(captor.capture());
            assertThat(captor.getValue()).hasSize(5);
        }

        @Test
        @DisplayName("관심 분야 6개 이상이면 C001")
        void tooManyInterests() {
            List<Interest> six = List.of(Interest.BRANDING, Interest.GAME, Interest.TRAVEL,
                    Interest.FASHION, Interest.EDUCATION, Interest.PHOTOGRAPHY);

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, request("모아프트", six, REQUIRED_IDS)),
                    ErrorCode.INVALID_INPUT);
            verify(userRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("닉네임이 공백 제거 후 2자 미만이거나 10자 초과면 C001")
        void invalidNickname() {
            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, request(" 모 ", null, REQUIRED_IDS)),
                    ErrorCode.INVALID_INPUT);
            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, request("가나다라마바사아자차카", null, REQUIRED_IDS)),
                    ErrorCode.INVALID_INPUT);
        }

        @Test
        @DisplayName("signup_token 없음·만료·위조는 모두 A015")
        void invalidSignupToken() {
            for (String token : new String[]{null, " ", BAD_TOKEN}) {
                assertErrorCode(() -> signupService.signup(token, validRequest()), ErrorCode.INVALID_SIGNUP_TOKEN);
            }
            verify(userRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("같은 소셜 계정으로 이미 가입했으면 A016")
        void alreadySignedUp() {
            when(userRepository.existsBySocialProviderAndOauthId(SocialProvider.KAKAO, "12345")).thenReturn(true);

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, validRequest()), ErrorCode.ALREADY_SIGNED_UP);
        }

        @Test
        @DisplayName("이미 쓰는 아이디면 U002")
        void duplicateUsername() {
            when(userRepository.existsByUsername("moaft_1")).thenReturn(true);

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, validRequest()), ErrorCode.DUPLICATE_USERNAME);
        }

        @Test
        @DisplayName("동시 가입으로 아이디 제약(UK_users_username)에 걸리면 U002")
        void duplicateUsernameRace() {
            when(userRepository.saveAndFlush(any(User.class))).thenThrow(uniqueViolation("UK_users_username"));

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, validRequest()), ErrorCode.DUPLICATE_USERNAME);
            verify(authService, never()).issueTokens(any());
        }

        @Test
        @DisplayName("동시 가입으로 소셜 계정 제약(UK_users_social)에 걸리면 A016")
        void sameSocialAccountRace() {
            when(userRepository.saveAndFlush(any(User.class))).thenThrow(uniqueViolation("UK_users_social"));

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, validRequest()), ErrorCode.ALREADY_SIGNED_UP);
            verify(authService, never()).issueTokens(any());
        }

        @Test
        @DisplayName("제약 이름이 MySQL 메시지에만 있어도 구분한다 (users.UK_users_social → A016)")
        void sameSocialAccountRace_fromMessage() {
            SQLException mysql = new SQLException("Duplicate entry 'KAKAO-12345' for key 'users.UK_users_social'");
            when(userRepository.saveAndFlush(any(User.class)))
                    .thenThrow(new DataIntegrityViolationException("duplicate", mysql));

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, validRequest()), ErrorCode.ALREADY_SIGNED_UP);
        }

        @Test
        @DisplayName("어느 제약인지 알 수 없으면 U002")
        void unknownConstraintRace() {
            when(userRepository.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("dup"));

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, validRequest()), ErrorCode.DUPLICATE_USERNAME);
        }

        @Test
        @DisplayName("필수 약관이 빠지면 A017 (빈 배열 포함)")
        void missingRequiredPolicy() {
            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, request("모아프트", null, List.of(1L, 3L))),
                    ErrorCode.REQUIRED_POLICY_NOT_AGREED);
            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, request("모아프트", null, List.of())),
                    ErrorCode.REQUIRED_POLICY_NOT_AGREED);
        }

        @Test
        @DisplayName("현재 약관이 아닌 id(없는 id·옛 버전)가 있으면 C001")
        void unknownPolicy() {
            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, request("모아프트", null, List.of(1L, 2L, 99L))),
                    ErrorCode.INVALID_INPUT);
        }
    }

    @Nested
    @DisplayName("회원가입 검사 순서: 입력값 → 토큰 → 이미 가입 → 아이디 중복 → 필수 약관")
    class SignupOrder {

        @Test
        @DisplayName("입력값 오류와 토큰 오류가 같이 있으면 C001")
        void inputBeforeToken() {
            assertErrorCode(() -> signupService.signup(BAD_TOKEN, request(" 모 ", null, REQUIRED_IDS)),
                    ErrorCode.INVALID_INPUT);
            verify(jwtProvider, never()).parseSignupToken(any());
        }

        @Test
        @DisplayName("토큰 오류가 있으면 DB 검사를 하지 않는다")
        void tokenBeforeDb() {
            assertErrorCode(() -> signupService.signup(BAD_TOKEN, validRequest()), ErrorCode.INVALID_SIGNUP_TOKEN);
            verifyNoInteractions(userRepository, policyDocumentRepository);
        }

        @Test
        @DisplayName("이미 가입 + 아이디 중복이면 A016")
        void alreadySignedUpBeforeDuplicate() {
            when(userRepository.existsBySocialProviderAndOauthId(SocialProvider.KAKAO, "12345")).thenReturn(true);
            when(userRepository.existsByUsername("moaft_1")).thenReturn(true);

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, validRequest()), ErrorCode.ALREADY_SIGNED_UP);
        }

        @Test
        @DisplayName("아이디 중복 + 필수 약관 미동의면 U002")
        void duplicateBeforePolicy() {
            when(userRepository.existsByUsername("moaft_1")).thenReturn(true);

            assertErrorCode(() -> signupService.signup(SIGNUP_TOKEN, request("모아프트", null, List.of())),
                    ErrorCode.DUPLICATE_USERNAME);
            verify(policyDocumentRepository, never()).findLatestOfEachType();
            verify(userPolicyDocumentRepository, never()).saveAll(anyList());
        }
    }

    @Nested
    @DisplayName("아이디 중복 확인")
    class UsernameCheck {

        @Test
        @DisplayName("쓰지 않는 아이디면 true, 쓰는 아이디면 false")
        void availability() {
            when(userRepository.existsByUsername("taken_id")).thenReturn(true);

            assertThat(signupService.isUsernameAvailable(SIGNUP_TOKEN, "new_id")).isTrue();
            assertThat(signupService.isUsernameAvailable(SIGNUP_TOKEN, "taken_id")).isFalse();
        }

        @Test
        @DisplayName("형식이 틀리면 C001 (대문자, 3자, 11자, 특수문자, null)")
        void invalidFormat() {
            for (String username : new String[]{"Moaft", "abc", "abcdefghijk", "moa-ft", null}) {
                assertErrorCode(() -> signupService.isUsernameAvailable(SIGNUP_TOKEN, username),
                        ErrorCode.INVALID_INPUT);
            }
            verify(userRepository, never()).existsByUsername(any());
        }

        @Test
        @DisplayName("signup_token 없음·만료·위조는 모두 A015 (DB 조회 안 함)")
        void invalidSignupToken() {
            for (String token : new String[]{null, " ", BAD_TOKEN}) {
                assertErrorCode(() -> signupService.isUsernameAvailable(token, "new_id"),
                        ErrorCode.INVALID_SIGNUP_TOKEN);
            }
            verify(userRepository, never()).existsByUsername(any());
        }
    }
}
