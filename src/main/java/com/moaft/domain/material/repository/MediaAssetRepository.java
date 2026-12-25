package com.moaft.domain.material.repository;

import com.moaft.domain.material.entity.MediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {
    public Optional<MediaAsset> findById(Long mediaAssetId);
}
