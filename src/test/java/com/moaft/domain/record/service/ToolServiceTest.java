package com.moaft.domain.record.service;

import com.moaft.domain.record.dto.ToolResponse;
import com.moaft.domain.record.entity.Tool;
import com.moaft.domain.record.repository.ToolRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToolServiceTest {

    private final ToolRepository repository = mock(ToolRepository.class);
    private final ToolService service = new ToolService(repository);

    @Test
    void mapsPresetToolsInRepositoryOrder() {
        var tools = List.of(tool(1L, "Midjourney"), tool(2L, "ChatGPT"));
        when(repository.findAllByIsPresetTrueOrderByIdAsc()).thenReturn(tools);

        assertThat(service.getPresetTools()).containsExactly(
                new ToolResponse(1L, "Midjourney"),
                new ToolResponse(2L, "ChatGPT"));
    }

    @Test
    void returnsEmptyListWhenNoPresetToolsExist() {
        when(repository.findAllByIsPresetTrueOrderByIdAsc()).thenReturn(List.of());

        assertThat(service.getPresetTools()).isEmpty();
    }

    private Tool tool(Long id, String name) {
        var tool = mock(Tool.class);
        when(tool.getId()).thenReturn(id);
        when(tool.getName()).thenReturn(name);
        return tool;
    }
}
