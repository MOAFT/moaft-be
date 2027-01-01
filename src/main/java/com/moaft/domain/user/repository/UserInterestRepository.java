package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.Interest;
import com.moaft.domain.user.entity.UserInterest;
import com.moaft.domain.user.entity.UserInterestId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserInterestRepository extends JpaRepository<UserInterest, UserInterestId> {
    @Query("""
            select ui.id.interest from UserInterest ui
            where ui.id.userId = :userId
            order by ui.id.interest asc
            """)
    List<Interest> findInterestsByUserId(@Param("userId") Long userId);
}
