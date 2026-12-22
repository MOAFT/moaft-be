package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.UserPolicyDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPolicyDocumentRepository extends JpaRepository<UserPolicyDocument, Long> {
}
