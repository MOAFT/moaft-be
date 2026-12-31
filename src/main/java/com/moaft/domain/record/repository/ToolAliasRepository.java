package com.moaft.domain.record.repository;

import com.moaft.domain.record.entity.ToolAlias;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ToolAliasRepository extends JpaRepository<ToolAlias, Long> {
    List<ToolAlias> findAllByToolIdInOrderByIdAsc(List<Long> toolIds);
}
