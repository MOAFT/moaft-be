package com.moaft.domain.user.service;

import com.moaft.domain.user.dto.SignupRequest;
import com.moaft.domain.user.dto.UsernameRule;
import com.moaft.domain.user.entity.Interest;
import com.moaft.domain.user.entity.PolicyDocument;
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
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SignupService {

    static final int MAX_INTERESTS = 5;
    static final int MIN_NICKNAME = 2;
    static final int MAX_NICKNAME = 10;

    private final JwtProvider jwtProvider;
    private final AuthService authService;
    private final UserRepository userRepository;
    private final UserInterestRepository userInterestRepository;
    private final PolicyDocumentRepository policyDocumentRepository;
    private final UserPolicyDocumentRepository userPolicyDocumentRepository;

    // 순서: 입력값(C001) → 토큰(A015) → 가입 여부(A016) → 아이디 중복(U002) → 필수 약관(A017)
    @Transactional
    public TokenPair signup(String signupToken, SignupRequest request) {
        // 입력값 (형식은 @Valid에서 먼저 걸러짐. 공백 제거 후 길이·관심 분야 개수는 여기서)
        String nickname = normalizeNickname(request.nickname());
        Set<Interest> interests = normalizeInterests(request.interests());

        // signup_token 검증 → A015
        SignupTokenClaims claims = jwtProvider.parseSignupToken(signupToken);

        // 같은 소셜 계정으로 이미 가입 → A016
        if (userRepository.existsBySocialProviderAndOauthId(claims.provider(), claims.oauthId())) {
            throw new BusinessException(ErrorCode.ALREADY_SIGNED_UP);
        }
        // 아이디 중복 → U002
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException(ErrorCode.DUPLICATE_USERNAME);
        }
        // 약관: 현재 약관이 아닌 id → C001, 필수 약관 미동의 → A017
        List<PolicyDocument> agreedPolicies = resolveAgreedPolicies(request.agreedPolicyDocumentIds());

        // 저장: 회원 → 약관 동의 → 관심 분야
        User user = saveUser(User.create(
                request.username(), nickname, claims.provider(), claims.oauthId()));
        userPolicyDocumentRepository.saveAll(agreedPolicies.stream()
                .map(policy -> UserPolicyDocument.agree(user, policy))
                .toList());
        userInterestRepository.saveAll(interests.stream()
                .map(interest -> UserInterest.create(user, interest))
                .toList());

        return authService.issueTokens(user);
    }

    // 검사 순서: 아이디 형식(C001) → 토큰(A015)
    @Transactional(readOnly = true)
    public boolean isUsernameAvailable(String signupToken, String username) {
        if (!UsernameRule.isValid(username)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        jwtProvider.parseSignupToken(signupToken); // 가입 중인 사용자만 (아이디 목록 무차별 조회 방지)
        return !userRepository.existsByUsername(username);
    }

    // 앞뒤 공백을 지운 뒤 2~10자 (중복 허용)
    private String normalizeNickname(String nickname) {
        String stripped = nickname == null ? "" : nickname.strip();
        if (stripped.length() < MIN_NICKNAME || stripped.length() > MAX_NICKNAME) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return stripped;
    }

    // 중복을 제거한 뒤 개수를 센다. 입력 순서는 유지
    private Set<Interest> normalizeInterests(List<Interest> interests) {
        if (interests == null) {
            return Set.of();
        }
        Set<Interest> distinct = new LinkedHashSet<>(interests);
        if (distinct.size() > MAX_INTERESTS) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return distinct;
    }

    // 현재 유효한(종류별 최신) 약관만 동의할 수 있고, 그중 필수 약관은 모두 포함돼야 한다
    private List<PolicyDocument> resolveAgreedPolicies(List<Long> agreedIds) {
        Set<Long> agreed = new LinkedHashSet<>(agreedIds); // null은 @NotNull에서 C001
        Map<Long, PolicyDocument> current = policyDocumentRepository.findLatestOfEachType().stream()
                .collect(Collectors.toMap(PolicyDocument::getId, Function.identity()));

        if (!current.keySet().containsAll(agreed)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT); // 없는 id 또는 옛 버전
        }
        boolean missingRequired = current.values().stream()
                .anyMatch(policy -> Boolean.TRUE.equals(policy.getIsRequired()) && !agreed.contains(policy.getId()));
        if (missingRequired) {
            throw new BusinessException(ErrorCode.REQUIRED_POLICY_NOT_AGREED);
        }
        return agreed.stream().map(current::get).toList();
    }

    // 동시에 같은 아이디나 같은 소셜 계정으로 가입하는 경우
    // DB 유니크 제약
    private User saveUser(User user) {
        try{
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            if (violates(e, "UK_users_social")) {
                throw new BusinessException(ErrorCode.ALREADY_SIGNED_UP);
            }
            throw new BusinessException(ErrorCode.DUPLICATE_USERNAME);
        }
    }

    // constraintName 포함 여부 확인
    // MySQL은 "users.UK_users_social" 형태로 줄 수 있어 contains로 비교
    private boolean violates(DataAccessException e, String constraintName) {
        if (e.getCause() instanceof ConstraintViolationException cve && cve.getConstraintName() != null) {
            return cve.getConstraintName().toLowerCase().contains(constraintName.toLowerCase());
        }
        String message = e.getMostSpecificCause().getMessage();
        return message != null && message.toLowerCase().contains(constraintName.toLowerCase());
    }
}
