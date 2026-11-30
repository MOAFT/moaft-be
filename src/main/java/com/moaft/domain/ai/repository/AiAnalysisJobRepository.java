package com.moaft.domain.ai.repository;

import com.moaft.domain.ai.entity.AiAnalysisJob;
import com.moaft.domain.ai.entity.AnalysisJobStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface AiAnalysisJobRepository extends JpaRepository<AiAnalysisJob, Long> {

    boolean existsByRecord_IdAndStatusIn(Long recordId, Collection<AnalysisJobStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from AiAnalysisJob job where job.id = :id")
    Optional<AiAnalysisJob> findByIdForUpdate(@Param("id") Long id);
}
