package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.PolicyDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PolicyDocumentRepository extends JpaRepository<PolicyDocument, Long> {

    // 문서 종류(SERVICE, PRIVACY)마다 가장 최근에 등록된 버전 하나씩
    @Query("""
            select p from PolicyDocument p
            where p.id in (select max(p2.id) from PolicyDocument p2 group by p2.documentType)
            order by p.documentType
            """)
    List<PolicyDocument> findLatestOfEachType();
}
