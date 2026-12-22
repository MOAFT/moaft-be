package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.UserInterest;
import com.moaft.domain.user.entity.UserInterestId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserInterestRepository extends JpaRepository<UserInterest, UserInterestId> {
}
