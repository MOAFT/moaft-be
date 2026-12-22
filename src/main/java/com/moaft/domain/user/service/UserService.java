package com.moaft.domain.user.service;

import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    // 회원과 연관 데이터는 DB FK(ON DELETE CASCADE / SET NULL)로 함께 정리
    @Transactional
    public void withdraw(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        userRepository.delete(user);
    }
}
