package com.moaft.domain.record.repository;

import com.moaft.domain.record.entity.Tool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=${TOOL_TEST_DB_URL}",
        "spring.datasource.username=${TOOL_TEST_DB_USERNAME}",
        "spring.datasource.password=${TOOL_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=none"
})
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EnabledIfEnvironmentVariable(named = "TOOL_TEST_DB_URL",
        matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/moaft_tool_test(?:[?].*)?")
@Sql(statements = "update tool set is_preset = false where is_preset = true")
class ToolRepositoryTest {

    @Autowired ToolRepository repository;
    @Autowired JdbcTemplate jdbc;

    @Test
    void returnsOnlyPresetToolsInIdOrder() {
        jdbc.update("""
                insert into tool (id, name, is_preset)
                values (-1, 'Test Alpha', true), (-2, 'Test Custom', false), (-3, 'Test Beta', true)
                """);

        assertThat(repository.findAllByIsPresetTrueOrderByIdAsc())
                .extracting(Tool::getName)
                .containsExactly("Test Beta", "Test Alpha");
    }

    @Test
    void returnsEmptyListWhenOnlyCustomToolsExist() {
        jdbc.update("insert into tool (name) values ('Test Custom')");

        assertThat(repository.findAllByIsPresetTrueOrderByIdAsc()).isEmpty();
    }
}
