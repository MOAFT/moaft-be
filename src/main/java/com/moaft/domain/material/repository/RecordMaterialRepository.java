package com.moaft.domain.material.repository;

import com.moaft.domain.material.entity.RecordMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecordMaterialRepository extends JpaRepository<RecordMaterial, Long> {
    boolean existsByMediaAssetId(Long mediaAssetId);
}
