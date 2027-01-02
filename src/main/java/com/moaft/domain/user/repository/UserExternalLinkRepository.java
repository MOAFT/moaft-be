package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.UserExternalLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserExternalLinkRepository extends JpaRepository<UserExternalLink, Long> {
    @Query("""
            select link.url from UserExternalLink link
            where link.user.id = :userId
            order by link.id asc
            limit 3
            """)
    List<String> findUrlsByUserId(@Param("userId") Long userId);
}
