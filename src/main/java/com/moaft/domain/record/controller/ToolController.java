package com.moaft.domain.record.controller;

import com.moaft.domain.record.dto.ToolResponse;
import com.moaft.domain.record.service.ToolService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tools")
@RequiredArgsConstructor
public class ToolController {

    private final ToolService toolService;

    @GetMapping
    public List<ToolResponse> getPresetTools() {
        return toolService.getPresetTools();
    }
}
