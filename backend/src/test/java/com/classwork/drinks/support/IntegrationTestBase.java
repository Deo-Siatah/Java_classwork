package com.classwork.drinks.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Base for tests that touch Postgres. Migrations are applied once per JVM against
 * {@code DATABASE_URL_TEST}; transactional tables are truncated before every test while reference data
 * (branches, drinks) survives.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void testDatabaseProperties(DynamicPropertyRegistry registry) {
        TestDatabase.migrate();
        registry.add("spring.datasource.url", TestEnvironment::testDatabaseUrl);
    }

    @BeforeEach
    protected void resetDatabase() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE order_items, orders, inventory, customers RESTART IDENTITY CASCADE");
    }
}
