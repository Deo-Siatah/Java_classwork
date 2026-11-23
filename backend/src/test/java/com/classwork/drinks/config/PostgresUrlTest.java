package com.classwork.drinks.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PostgresUrlTest {

    @Test
    void convertsLibpqUrlAndExtractsCredentials() {
        PostgresUrl.Parsed parsed = PostgresUrl.parse(
                "postgresql://neondb_owner:s3cr%40t@ep-cool-123.eu-central-1.aws.neon.tech:5432/drinks?sslmode=require");

        assertThat(parsed.jdbcUrl())
                .isEqualTo("jdbc:postgresql://ep-cool-123.eu-central-1.aws.neon.tech:5432/drinks?sslmode=require");
        assertThat(parsed.username()).isEqualTo("neondb_owner");
        assertThat(parsed.password()).isEqualTo("s3cr@t");
    }

    @Test
    void convertsUrlWithoutPortOrDatabasePath() {
        PostgresUrl.Parsed parsed = PostgresUrl.parse(
                "postgres://owner:pw@ep-quiet-456.eu-central-1.aws.neon.tech/neondb?sslmode=require");

        assertThat(parsed.jdbcUrl())
                .isEqualTo("jdbc:postgresql://ep-quiet-456.eu-central-1.aws.neon.tech/neondb?sslmode=require");
        assertThat(parsed.username()).isEqualTo("owner");
    }

    @Test
    void passesJdbcUrlThroughWithoutCredentials() {
        PostgresUrl.Parsed parsed = PostgresUrl.parse("jdbc:postgresql://localhost:5432/drinks");

        assertThat(parsed.jdbcUrl()).isEqualTo("jdbc:postgresql://localhost:5432/drinks");
        assertThat(parsed.username()).isNull();
        assertThat(parsed.password()).isNull();
    }

    @Test
    void rejectsUnknownScheme() {
        assertThatThrownBy(() -> PostgresUrl.parse("mysql://localhost/drinks"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported database URL scheme");
    }

    @Test
    void rejectsBlankUrl() {
        assertThatThrownBy(() -> PostgresUrl.parse("  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
    }
}
