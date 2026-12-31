package com.moaft.domain.record.dto;

import com.moaft.domain.record.entity.Tool;

import java.util.List;

public record ToolResponse(Long toolId, String name, List<String> aliases) {
    public static ToolResponse from(Tool tool, List<String> aliases) {
        return new ToolResponse(tool.getId(), tool.getName(), List.copyOf(aliases));
    }
}
