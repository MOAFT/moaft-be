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
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.not;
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
                        [
                          {"tool_id":301,"name":"Test Beta","aliases":[]},
                          {"tool_id":302,"name":"Test Alpha","aliases":[]}
                        ]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    @Sql({"/db/seed.sql", "/db/seed.sql"})
    void returnsAliasesForEverySeededTool() throws Exception {
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(87))
                .andExpect(jsonPath("$[*].aliases", everyItem(not(empty()))))
                .andExpect(jsonPath("$[?(@.name == 'ChatGPT')].aliases[0]").value("챗지피티"));
    }

    @Test
    void associatesSharedAliasesByIdAfterRename() throws Exception {
        jdbc.update("""
                insert into tool (id, name, is_preset)
                values (-2, 'First Tool', true), (-1, 'Second Tool', true)
                """);
        jdbc.update("""
                insert into tool_alias (tool_id, alias)
                values (-2, '공통'), (-1, '공통'), (-2, '첫 번째')
                """);
        jdbc.update("update tool set name = 'Renamed' where id = -2");

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(1L)))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"tool_id":-2,"name":"Renamed","aliases":["공통","첫 번째"]},
                          {"tool_id":-1,"name":"Second Tool","aliases":["공통"]}
                        ]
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
