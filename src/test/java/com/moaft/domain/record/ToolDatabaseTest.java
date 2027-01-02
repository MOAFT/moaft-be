package com.moaft.domain.record;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "TOOL_TEST_DB_URL",
        matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/moaft_tool_test(?:[?].*)?")
@TestPropertySource(properties = {
        "spring.datasource.url=${TOOL_TEST_DB_URL}",
        "spring.datasource.username=${TOOL_TEST_DB_USERNAME}",
        "spring.datasource.password=${TOOL_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=none"
})
@Transactional
@Sql(statements = "update tool set is_preset = false where is_preset = true")
public @interface ToolDatabaseTest {
}
