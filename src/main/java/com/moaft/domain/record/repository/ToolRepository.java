package com.moaft.domain.record.repository;

import com.moaft.domain.record.entity.Tool;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ToolRepository extends JpaRepository<Tool, Long> {
    List<Tool> findAllByIsPresetTrueOrderByIdAsc();
}
