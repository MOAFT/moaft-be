package com.moaft.domain.record.service;

import com.moaft.domain.record.dto.ToolResponse;
import com.moaft.domain.record.entity.Tool;
import com.moaft.domain.record.entity.ToolAlias;
import com.moaft.domain.record.repository.ToolAliasRepository;
import com.moaft.domain.record.repository.ToolRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ToolServiceTest {

    private final ToolRepository repository = mock(ToolRepository.class);
    private final ToolAliasRepository aliases = mock(ToolAliasRepository.class);
    private final ToolService service = new ToolService(repository, aliases);

    @Test
    void mapsPresetToolsInRepositoryOrder() {
        var tools = List.of(tool(1L, "Midjourney"), tool(2L, "ChatGPT"));
        when(repository.findAllByIsPresetTrueOrderByIdAsc()).thenReturn(tools);
        var rows = List.of(alias(tools.getFirst(), "미드저니"), alias(tools.getFirst(), "MJ"));
        when(aliases.findAllByToolIdInOrderByIdAsc(List.of(1L, 2L))).thenReturn(rows);

        assertThat(service.getPresetTools()).containsExactly(
                new ToolResponse(1L, "Midjourney", List.of("미드저니", "MJ")),
                new ToolResponse(2L, "ChatGPT", List.of()));
    }

    @Test
    void returnsEmptyListWhenNoPresetToolsExist() {
        when(repository.findAllByIsPresetTrueOrderByIdAsc()).thenReturn(List.of());

        assertThat(service.getPresetTools()).isEmpty();
        verifyNoInteractions(aliases);
    }

    private ToolAlias alias(Tool tool, String value) {
        var alias = mock(ToolAlias.class);
        when(alias.getTool()).thenReturn(tool);
        when(alias.getAlias()).thenReturn(value);
        return alias;
    }

    private Tool tool(Long id, String name) {
        var tool = mock(Tool.class);
        when(tool.getId()).thenReturn(id);
        when(tool.getName()).thenReturn(name);
        return tool;
    }
}
