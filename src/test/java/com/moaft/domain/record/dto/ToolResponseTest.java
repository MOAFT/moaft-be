package com.moaft.domain.record.dto;

import com.moaft.domain.record.entity.Tool;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToolResponseTest {

    @Test
    void serializesToolIdNameAndAliases() {
        var tool = mock(Tool.class);
        when(tool.getId()).thenReturn(1L);
        when(tool.getName()).thenReturn("ChatGPT");
        var mapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();

        var json = mapper.writeValueAsString(List.of(ToolResponse.from(tool, List.of("챗지피티", "GPT"))));

        assertThat(mapper.readTree(json)).isEqualTo(mapper.readTree("""
                [{"tool_id": 1, "name": "ChatGPT", "aliases": ["챗지피티", "GPT"]}]
                """));
    }
}
