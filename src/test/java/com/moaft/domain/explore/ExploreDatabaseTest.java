package com.moaft.domain.explore;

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
@EnabledIfEnvironmentVariable(named = "EXPLORE_TEST_DB_URL",
        matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/moaft_explore_test(?:[?].*)?")
@TestPropertySource(properties = {
        "spring.datasource.url=${EXPLORE_TEST_DB_URL}",
        "spring.datasource.username=${EXPLORE_TEST_DB_USERNAME}",
        "spring.datasource.password=${EXPLORE_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=none"
})
@Transactional
@Sql("/explore/public-records.sql")
public @interface ExploreDatabaseTest {
}
