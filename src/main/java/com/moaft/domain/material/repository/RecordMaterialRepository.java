package com.moaft.domain.material.repository;

import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.record.entity.Record;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface RecordMaterialRepository extends JpaRepository<RecordMaterial, Long> {
    boolean existsByMediaAssetId(Long mediaAssetId);

    List<RecordMaterial> findByRecordAndMaterialRoleIn(Record record, Collection<MaterialRole> roles);
}
