package com.classwork.drinks.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class TestDatabaseTest extends IntegrationTestBase {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void migrationsCreateTheFullSchema() {
        Integer tables = jdbcTemplate.queryForObject("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('branches', 'drinks', 'inventory', 'customers', 'orders', 'order_items')
                """, Integer.class);

        assertThat(tables).isEqualTo(6);
    }

    @Test
    void branchesAndDrinksAreSeeded() {
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM branches", Integer.class)).isEqualTo(4);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM drinks", Integer.class)).isEqualTo(10);
    }

    @Test
    void resetClearsTransactionalTablesButKeepsReferenceData() {
        Integer branchId = jdbcTemplate.queryForObject(
                "SELECT branch_id FROM branches WHERE branch_name = 'NAIROBI'", Integer.class);
        Integer customerId = jdbcTemplate.queryForObject(
                "INSERT INTO customers (full_name, phone_number) VALUES ('Test Buyer', '0700000000') RETURNING customer_id",
                Integer.class);
        jdbcTemplate.update(
                "INSERT INTO orders (customer_id, branch_id, total_amount) VALUES (?, ?, 100.00)",
                customerId, branchId);

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM orders", Integer.class)).isEqualTo(1);

        resetDatabase();

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM orders", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM customers", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM branches", Integer.class)).isEqualTo(4);
    }
}
