package com.moaft.domain.record.service;

import com.moaft.domain.record.dto.ToolResponse;
import com.moaft.domain.record.entity.Tool;
import com.moaft.domain.record.entity.ToolAlias;
import com.moaft.domain.record.repository.ToolAliasRepository;
import com.moaft.domain.record.repository.ToolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ToolService {

    private final ToolRepository toolRepository;
    private final ToolAliasRepository toolAliasRepository;

    @Transactional(readOnly = true)
    public List<ToolResponse> getPresetTools() {
        List<Tool> tools = toolRepository.findAllByIsPresetTrueOrderByIdAsc();
        if (tools.isEmpty()) {
            return List.of();
        }

        List<Long> toolIds = tools.stream().map(Tool::getId).toList();
        Map<Long, List<String>> aliasesByToolId = toolAliasRepository.findAllByToolIdInOrderByIdAsc(toolIds)
                .stream()
                .collect(Collectors.groupingBy(
                        alias -> alias.getTool().getId(),
                        Collectors.mapping(ToolAlias::getAlias, Collectors.toList())));

        return tools.stream()
                .map(tool -> ToolResponse.from(tool, aliasesByToolId.getOrDefault(tool.getId(), List.of())))
                .toList();
    }
}
