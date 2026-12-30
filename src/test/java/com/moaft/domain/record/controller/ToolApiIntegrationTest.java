package com.moaft.domain.record.controller;

import com.moaft.domain.record.ToolDatabaseTest;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.security.jwt.JwtProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.ai.google.genai.api-key=unused",
        "jwt.secret=YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE="
})
@AutoConfigureMockMvc
@ToolDatabaseTest
class ToolApiIntegrationTest {

    private static final String PATH = "/api/v1/tools";

    @Autowired MockMvc mvc;
    @Autowired JwtProvider jwtProvider;
    @Autowired JdbcTemplate jdbc;

    @Test
    void returnsOnlyPresetToolsInIdOrder() throws Exception {
        jdbc.update("""
                insert into tool (id, name, is_preset)
                values (302, 'Test Alpha', true), (303, 'Custom', false), (301, 'Test Beta', true)
                """);

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(1L)))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"tool_id":301,"name":"Test Beta"},{"tool_id":302,"name":"Test Alpha"}]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void returnsEmptyArrayWhenNoPresetsExist() throws Exception {
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(1L)))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get(PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
    }
}
