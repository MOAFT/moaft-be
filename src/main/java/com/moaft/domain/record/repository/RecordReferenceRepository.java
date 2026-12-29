package com.moaft.domain.record.repository;

import com.moaft.domain.record.entity.RecordReference;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecordReferenceRepository extends JpaRepository<RecordReference, Long> {
}
