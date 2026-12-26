package com.moaft.domain.record.dto;

import com.moaft.domain.record.entity.Tool;

public record ToolResponse(Long toolId, String name) {
    public static ToolResponse from(Tool tool) {
        return new ToolResponse(tool.getId(), tool.getName());
    }
}
