package com.moaft.domain.record.repository;

import com.moaft.domain.record.ToolDatabaseTest;
import com.moaft.domain.record.entity.Tool;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ToolDatabaseTest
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
